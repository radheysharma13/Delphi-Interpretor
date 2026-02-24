import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class DelphiInterpreter extends pascalBaseVisitor<Object> {
    private final Map<String, ClassInfo> classes = new HashMap<>();
    private final Map<String, MethodInfo> globalFunctions = new HashMap<>();
    private final Map<String, MethodInfo> globalProcedures = new HashMap<>();
    private final Deque<Map<String, Object>> scopes = new ArrayDeque<>();
    private final Deque<Map<String, String>> typeScopes = new ArrayDeque<>();
    private final Scanner scanner = new Scanner(System.in);
    private final List<Instance> allocatedInstances = new ArrayList<>();

    private Instance currentInstance;
    private String currentClassName;
    private String currentFunctionName;

    public void interpret(pascalParser.ProgramContext program) {
        scopes.push(new HashMap<>());
        typeScopes.push(new HashMap<>());
        collectGlobalDefinitions(program.block());
        executeBlock(program.block());
        destroyAllInstances();
        scopes.pop();
        typeScopes.pop();
    }

    private void collectGlobalDefinitions(pascalParser.BlockContext block) {
        for (pascalParser.TypeDefinitionPartContext typePart : block.typeDefinitionPart()) {
            for (pascalParser.TypeDefinitionContext typeDef : typePart.typeDefinition()) {
                collectTypeDefinition(typeDef);
            }
        }

        for (pascalParser.ConstructorDefinitionContext ctor : block.constructorDefinition()) {
            registerConstructor(ctor);
        }
        for (pascalParser.DestructorDefinitionContext dtor : block.destructorDefinition()) {
            registerDestructor(dtor);
        }

        for (pascalParser.ProcedureAndFunctionDeclarationPartContext procPart : block.procedureAndFunctionDeclarationPart()) {
            pascalParser.ProcedureOrFunctionDeclarationContext decl = procPart.procedureOrFunctionDeclaration();
            if (decl.procedureDeclaration() != null) {
                registerProcedure(decl.procedureDeclaration());
            } else if (decl.functionDeclaration() != null) {
                registerFunction(decl.functionDeclaration());
            }
        }
    }

    private void collectTypeDefinition(pascalParser.TypeDefinitionContext typeDef) {
        if (typeDef.type_() == null) {
            return;
        }
        pascalParser.StructuredTypeContext structured = typeDef.type_().structuredType();
        if (structured == null) {
            return;
        }
        pascalParser.UnpackedStructuredTypeContext unpacked = structured.unpackedStructuredType();
        if (unpacked == null) {
            return;
        }
        if (unpacked.classType() != null) {
            String className = typeDef.identifier().getText();
            ClassInfo info = parseClassType(className, unpacked.classType());
            classes.put(className, info);
        }
        if (unpacked.interfaceType() != null) {
            String interfaceName = typeDef.identifier().getText();
            ClassInfo info = new ClassInfo(interfaceName, null, true);
            classes.put(interfaceName, info);
        }
    }

    private ClassInfo parseClassType(String className, pascalParser.ClassTypeContext classType) {
        String parentName = null;
        if (classType.identifier() != null) {
            parentName = classType.identifier().getText();
        }
        ClassInfo info = new ClassInfo(className, parentName, false);

        pascalParser.ClassBodyContext body = classType.classBody();
        if (body == null) {
            return info;
        }

        Visibility currentVisibility = Visibility.PUBLIC;
        for (int i = 0; i < body.getChildCount(); i++) {
            if (body.getChild(i) instanceof org.antlr.v4.runtime.tree.TerminalNode) {
                String token = body.getChild(i).getText();
                if (token.equalsIgnoreCase("public")) {
                    currentVisibility = Visibility.PUBLIC;
                } else if (token.equalsIgnoreCase("private")) {
                    currentVisibility = Visibility.PRIVATE;
                }
                continue;
            }
            if (body.getChild(i) instanceof pascalParser.ClassTagContext) {
                pascalParser.ClassTagContext tag = (pascalParser.ClassTagContext) body.getChild(i);
                String fieldName = null;
                String typeName = null;
                if (tag.identifier() != null && tag.identifier().size() >= 2) {
                    fieldName = tag.identifier(0).getText();
                    typeName = tag.identifier(1).getText();
                } else if (tag.tag() != null && tag.tag().identifier() != null) {
                    fieldName = tag.tag().identifier().getText();
                    typeName = tag.tag().typeIdentifier().getText();
                }
                if (fieldName != null && typeName != null) {
                    info.fields.put(fieldName.toLowerCase(), new FieldInfo(fieldName, typeName, currentVisibility, className));
                }
            }
        }

        return info;
    }

    private void registerProcedure(pascalParser.ProcedureDeclarationContext decl) {
        String name = decl.identifier(0).getText();
        String className = null;
        if (decl.identifier().size() > 1) {
            className = decl.identifier(0).getText();
            name = decl.identifier(1).getText();
        }
        MethodInfo method = new MethodInfo(name, className, false, decl.formalParameterList(), decl.block());
        if (className == null) {
            globalProcedures.put(name.toLowerCase(), method);
        } else {
            ClassInfo info = classes.get(className);
            if (info != null) {
                info.methods.put(name.toLowerCase(), method);
            }
        }
    }

    private void registerFunction(pascalParser.FunctionDeclarationContext decl) {
        String name = decl.identifier(0).getText();
        String className = null;
        if (decl.identifier().size() > 1) {
            className = decl.identifier(0).getText();
            name = decl.identifier(1).getText();
        }
        String returnType = decl.resultType() != null ? decl.resultType().getText().toLowerCase() : "integer";
        MethodInfo method = new MethodInfo(name, className, true, decl.formalParameterList(), decl.block(), returnType);
        if (className == null) {
            globalFunctions.put(name.toLowerCase(), method);
        } else {
            ClassInfo info = classes.get(className);
            if (info != null) {
                info.methods.put(name.toLowerCase(), method);
            }
        }
    }

    private void registerConstructor(pascalParser.ConstructorDefinitionContext ctor) {
        String className = ctor.identifier().getText();
        ClassInfo info = classes.get(className);
        if (info == null) {
            return;
        }
        MethodInfo method = new MethodInfo("Create", className, false, ctor.formalParameterList(), ctor.block());
        info.constructor = method;
    }

    private void registerDestructor(pascalParser.DestructorDefinitionContext dtor) {
        String className = dtor.identifier().getText();
        ClassInfo info = classes.get(className);
        if (info == null) {
            return;
        }
        MethodInfo method = new MethodInfo("Destroy", className, false, dtor.formalParameterList(), dtor.block());
        info.destructor = method;
    }

    private void executeBlock(pascalParser.BlockContext block) {
        for (pascalParser.VariableDeclarationPartContext varPart : block.variableDeclarationPart()) {
            declareVariables(varPart);
        }
        visitCompoundStatement(block.compoundStatement());
    }

    private void declareVariables(pascalParser.VariableDeclarationPartContext varPart) {
        for (pascalParser.VariableDeclarationContext varDecl : varPart.variableDeclaration()) {
            String typeName = varDecl.type_().getText();
            for (pascalParser.IdentifierContext id : varDecl.identifierList().identifier()) {
                String name = id.getText().toLowerCase();
                Object defaultValue = defaultValueForType(typeName);
                scopes.peek().put(name, defaultValue);
                typeScopes.peek().put(name, typeName.toLowerCase());
            }
        }
    }

    private Object defaultValueForType(String typeName) {
        if (typeName == null) {
            return null;
        }
        String t = typeName.toLowerCase();
        if (t.equals("integer")) {
            return 0;
        }
        if (t.equals("real")) {
            return 0.0;
        }
        if (t.equals("boolean")) {
            return false;
        }
        if (t.equals("string")) {
            return "";
        }
        return null;
    }

    @Override
    public Object visitCompoundStatement(pascalParser.CompoundStatementContext ctx) {
        return visitStatements(ctx.statements());
    }

    @Override
    public Object visitStatements(pascalParser.StatementsContext ctx) {
        for (pascalParser.StatementContext stmt : ctx.statement()) {
            visit(stmt);
        }
        return null;
    }

    @Override
    public Object visitIfStatement(pascalParser.IfStatementContext ctx) {
        boolean cond = toBoolean(visit(ctx.expression()));
        if (cond) {
            visit(ctx.statement(0));
        } else if (ctx.statement().size() > 1) {
            visit(ctx.statement(1));
        }
        return null;
    }

    @Override
    public Object visitWhileStatement(pascalParser.WhileStatementContext ctx) {
        while (toBoolean(visit(ctx.expression()))) {
            visit(ctx.statement());
        }
        return null;
    }

    @Override
    public Object visitRepeatStatement(pascalParser.RepeatStatementContext ctx) {
        do {
            visitStatements(ctx.statements());
        } while (!toBoolean(visit(ctx.expression())));
        return null;
    }

    @Override
    public Object visitForStatement(pascalParser.ForStatementContext ctx) {
        String varName = ctx.identifier().getText();
        int start = toInt(visit(ctx.forList().initialValue().expression()));
        int end = toInt(visit(ctx.forList().finalValue().expression()));
        boolean down = ctx.forList().DOWNTO() != null;
        if (!down) {
            for (int i = start; i <= end; i++) {
                setInScope(varName.toLowerCase(), i);
                visit(ctx.statement());
            }
        } else {
            for (int i = start; i >= end; i--) {
                setInScope(varName.toLowerCase(), i);
                visit(ctx.statement());
            }
        }
        return null;
    }

    @Override
    public Object visitAssignmentStatement(pascalParser.AssignmentStatementContext ctx) {
        if (ctx.objectType() != null) {
            Instance instance = createInstance(ctx.objectType());
            assignVariable(ctx.variable(), instance);
            return null;
        }
        Object value = visit(ctx.expression());
        assignVariable(ctx.variable(), value);
        return null;
    }

    private Instance createInstance(pascalParser.ObjectTypeContext objectType) {
        String className = objectType.identifier().getText();
        ClassInfo info = classes.get(className);
        if (info == null) {
            throw new RuntimeException("Unknown class: " + className);
        }
        Instance instance = new Instance(info);
        allocatedInstances.add(instance);
        List<Object> args = new ArrayList<>();
        if (objectType.parameterList() != null) {
            args = evalParameterList(objectType.parameterList());
        }
        if (info.constructor != null) {
            callMethod(instance, info.constructor, args);
        }
        return instance;
    }

    @Override
    public Object visitProcedureStatement(pascalParser.ProcedureStatementContext ctx) {
        if (ctx.identifier().size() == 1) {
            String name = ctx.identifier(0).getText();
            List<Object> args = ctx.parameterList() == null ? new ArrayList<>() : evalParameterList(ctx.parameterList());
            if (handleBuiltinProcedure(name, ctx.parameterList())) {
                return null;
            }
            MethodInfo proc = globalProcedures.get(name.toLowerCase());
            if (proc == null) {
                throw new RuntimeException("Unknown procedure: " + name);
            }
            callMethod(null, proc, args);
            return null;
        }

        String targetName = ctx.identifier(0).getText();
        String methodName = ctx.identifier(1).getText();
        Object target = resolveIdentifierValue(targetName);
        if (!(target instanceof Instance)) {
            throw new RuntimeException("Not an object: " + targetName);
        }
        Instance targetInstance = (Instance) target;
        if (methodName.equalsIgnoreCase("Destroy")) {
            destroyInstance(targetInstance);
            return null;
        }
        MethodInfo method = targetInstance.classInfo.resolveMethod(methodName);
        if (method == null) {
            throw new RuntimeException("Unknown method: " + methodName);
        }
        List<Object> args = ctx.parameterList() == null ? new ArrayList<>() : evalParameterList(ctx.parameterList());
        callMethod(targetInstance, method, args);
        return null;
    }

    @Override
    public Object visitFunctionDesignator(pascalParser.FunctionDesignatorContext ctx) {
        if (ctx.identifier().size() == 1) {
            String name = ctx.identifier(0).getText();
            MethodInfo fn = globalFunctions.get(name.toLowerCase());
            if (fn == null) {
                throw new RuntimeException("Unknown function: " + name);
            }
            List<Object> args = ctx.parameterList() == null ? new ArrayList<>() : evalParameterList(ctx.parameterList());
            return callMethod(null, fn, args);
        }

        String left = ctx.identifier(0).getText();
        String right = ctx.identifier(1).getText();
        List<Object> args = ctx.parameterList() == null ? new ArrayList<>() : evalParameterList(ctx.parameterList());

        if (right.equalsIgnoreCase("Create") && classes.containsKey(left)) {
            ClassInfo info = classes.get(left);
            Instance instance = new Instance(info);
            allocatedInstances.add(instance);
            if (info.constructor != null) {
                callMethod(instance, info.constructor, args);
            }
            return instance;
        }

        Object target = resolveIdentifierValue(left);
        if (!(target instanceof Instance)) {
            throw new RuntimeException("Not an object: " + left);
        }
        MethodInfo method = ((Instance) target).classInfo.resolveMethod(right);
        if (method == null) {
            throw new RuntimeException("Unknown method: " + right);
        }
        return callMethod((Instance) target, method, args);
    }

    private boolean handleBuiltinProcedure(String name, pascalParser.ParameterListContext params) {
        String n = name.toLowerCase();
        if (!n.equals("writeln") && !n.equals("write") && !n.equals("readln") && !n.equals("read")) {
            return false;
        }

        if (n.equals("readln") || n.equals("read")) {
            if (params == null) {
                if (n.equals("readln")) {
                    scanner.nextLine();
                } else {
                    scanner.next();
                }
                return true;
            }
            for (pascalParser.ActualParameterContext ap : params.actualParameter()) {
                pascalParser.ExpressionContext expr = ap.expression();
                pascalParser.VariableContext var = extractVariable(expr);
                if (var == null) {
                    throw new RuntimeException("read/readln requires variable parameters");
                }
                String varName = var.identifier(0).getText().toLowerCase();
                String varType = getVariableType(varName);
                String text = n.equals("readln") ? scanner.nextLine() : scanner.next();
                Object value;
                if (varType != null && varType.equals("string")) {
                    value = text;
                } else if (varType != null && varType.equals("real")) {
                    try {
                        value = Double.parseDouble(text);
                    } catch (NumberFormatException e) {
                        value = text;
                    }
                } else if (varType != null && varType.equals("boolean")) {
                    value = text.equalsIgnoreCase("true") || text.equals("1");
                } else {
                    if (text.matches("-?\\d+")) {
                        value = Integer.parseInt(text);
                    } else {
                        value = text;
                    }
                }
                assignVariable(var, value);
            }
            return true;
        }

        StringBuilder out = new StringBuilder();
        if (params != null) {
            List<Object> values = evalParameterList(params);
            for (Object v : values) {
                out.append(stringify(v));
            }
        }
        if (n.equals("writeln")) {
            System.out.println(out);
        } else {
            System.out.print(out);
        }
        return true;
    }

    private pascalParser.VariableContext extractVariable(pascalParser.ExpressionContext expr) {
        if (expr.relationaloperator() != null) {
            return null;
        }
        pascalParser.SimpleExpressionContext se = expr.simpleExpression();
        if (se == null || se.term() == null) {
            return null;
        }
        pascalParser.TermContext term = se.term();
        if (term.multiplicativeoperator() != null) {
            return null;
        }
        pascalParser.SignedFactorContext sf = term.signedFactor();
        if (sf == null || sf.factor() == null) {
            return null;
        }
        return sf.factor().variable();
    }

    private List<Object> evalParameterList(pascalParser.ParameterListContext params) {
        List<Object> values = new ArrayList<>();
        for (pascalParser.ActualParameterContext ap : params.actualParameter()) {
            values.add(visit(ap.expression()));
        }
        return values;
    }

    @Override
    public Object visitVariable(pascalParser.VariableContext ctx) {
        return resolveVariableValue(ctx);
    }

    private Object resolveIdentifierValue(String name) {
        String key = name.toLowerCase();
        
        // Check if this is a field of the current instance first
        if (currentInstance != null) {
            FieldInfo field = currentInstance.classInfo.resolveField(key);
            if (field != null) {
                return currentInstance.fields.get(key);
            }
        }
        
        // Then check scopes
        for (Map<String, Object> scope : scopes) {
            if (scope.containsKey(key)) {
                return scope.get(key);
            }
        }
        return null;
    }

    private Object resolveVariableValue(pascalParser.VariableContext ctx) {
        List<org.antlr.v4.runtime.tree.ParseTree> children = ctx.children;
        String baseName = ctx.identifier(0).getText();
        Object base = resolveIdentifierValue(baseName);
        if (children.size() == 1) {
            return base;
        }

        Object current = base;
        int index = 1;
        while (index < children.size()) {
            String token = children.get(index).getText();
            if (token.equals(".")) {
                String field = children.get(index + 1).getText();
                if (!(current instanceof Instance)) {
                    throw new RuntimeException("Not an object: " + baseName);
                }
                current = getFieldValue((Instance) current, field);
                index += 2;
                continue;
            }
            if (token.equals("^") || token.equals("[")) {
                throw new RuntimeException("Pointer or array access not supported in interpreter");
            }
            index++;
        }
        return current;
    }

    private void assignVariable(pascalParser.VariableContext ctx, Object value) {
        if (ctx.children.size() == 1) {
            String name = ctx.identifier(0).getText().toLowerCase();
            // Check if this is a field of the current instance
            if (currentInstance != null) {
                FieldInfo field = currentInstance.classInfo.resolveField(name);
                if (field != null) {
                    currentInstance.fields.put(name, value);
                    return;
                }
            }
            setInScope(name, value);
            return;
        }

        Object current = resolveIdentifierValue(ctx.identifier(0).getText());
        int index = 1;
        while (index < ctx.children.size()) {
            String token = ctx.children.get(index).getText();
            if (token.equals(".")) {
                String field = ctx.children.get(index + 1).getText();
                if (!(current instanceof Instance)) {
                    throw new RuntimeException("Not an object for field set: " + field);
                }
                if (index + 2 >= ctx.children.size()) {
                    setFieldValue((Instance) current, field, value);
                    return;
                }
                current = getFieldValue((Instance) current, field);
                index += 2;
                continue;
            }
            if (token.equals("^") || token.equals("[")) {
                throw new RuntimeException("Pointer or array assignment not supported");
            }
            index++;
        }
    }

    private void setInScope(String name, Object value) {
        String key = name.toLowerCase();
        for (Map<String, Object> scope : scopes) {
            if (scope.containsKey(key)) {
                String expectedType = getVariableType(key);
                String actualType = inferType(value);
                if (!isTypeCompatible(expectedType, actualType)) {
                    throw new RuntimeException("Type mismatch: cannot assign " + actualType + " to " + expectedType + " variable " + name);
                }
                scope.put(key, value);
                return;
            }
        }
        scopes.peek().put(key, value);
    }

    private Object getFieldValue(Instance instance, String field) {
        FieldInfo fieldInfo = instance.classInfo.resolveField(field);
        if (fieldInfo == null) {
            throw new RuntimeException("Unknown field: " + field);
        }
        checkVisibility(fieldInfo);
        return instance.fields.get(field.toLowerCase());
    }

    private void setFieldValue(Instance instance, String field, Object value) {
        FieldInfo fieldInfo = instance.classInfo.resolveField(field);
        if (fieldInfo == null) {
            throw new RuntimeException("Unknown field: " + field);
        }
        checkVisibility(fieldInfo);
        instance.fields.put(field.toLowerCase(), value);
    }

    private void checkVisibility(FieldInfo fieldInfo) {
        if (fieldInfo.visibility == Visibility.PRIVATE) {
            if (currentClassName == null || !currentClassName.equalsIgnoreCase(fieldInfo.declaringClass)) {
                throw new RuntimeException("Private field access: " + fieldInfo.name);
            }
        }
    }

    private Object callMethod(Instance instance, MethodInfo method, List<Object> args) {
        scopes.push(new HashMap<>());
        typeScopes.push(new HashMap<>());
        Instance prevInstance = currentInstance;
        String prevClass = currentClassName;
        String prevFunction = currentFunctionName;

        currentInstance = instance;
        currentClassName = method.declaringClass;
        currentFunctionName = method.isFunction ? method.name : null;

        bindParameters(method, args);
        executeBlock(method.block);

        Object result = null;
        if (method.isFunction) {
            result = resolveIdentifierValue(method.name);
        }

        currentInstance = prevInstance;
        currentClassName = prevClass;
        currentFunctionName = prevFunction;
        scopes.pop();
        typeScopes.pop();

        return result;
    }

    private void bindParameters(MethodInfo method, List<Object> args) {
        List<String> params = method.paramNames;
        for (int i = 0; i < params.size(); i++) {
            String paramName = params.get(i).toLowerCase();
            Object value = i < args.size() ? args.get(i) : null;
            scopes.peek().put(paramName, value);
            typeScopes.peek().put(paramName, inferType(value));
        }
        if (method.isFunction) {
            scopes.peek().put(method.name.toLowerCase(), null);
            typeScopes.peek().put(method.name.toLowerCase(), method.returnType != null ? method.returnType : "integer");
        }
        if (currentInstance != null) {
            scopes.peek().put("self", currentInstance);
            typeScopes.peek().put("self", "object");
        }
    }

    @Override
    public Object visitExpression(pascalParser.ExpressionContext ctx) {
        Object left = visit(ctx.simpleExpression());
        if (ctx.relationaloperator() == null) {
            return left;
        }
        Object right = visit(ctx.expression());
        String op = ctx.relationaloperator().getText();
        return evalRelational(left, right, op);
    }

    @Override
    public Object visitSimpleExpression(pascalParser.SimpleExpressionContext ctx) {
        Object left = visit(ctx.term());
        if (ctx.additiveoperator() == null) {
            return left;
        }
        Object right = visit(ctx.simpleExpression());
        String op = ctx.additiveoperator().getText();
        return evalAdditive(left, right, op);
    }

    @Override
    public Object visitTerm(pascalParser.TermContext ctx) {
        Object left = visit(ctx.signedFactor());
        if (ctx.multiplicativeoperator() == null) {
            return left;
        }
        Object right = visit(ctx.term());
        String op = ctx.multiplicativeoperator().getText();
        return evalMultiplicative(left, right, op);
    }

    @Override
    public Object visitSignedFactor(pascalParser.SignedFactorContext ctx) {
        Object value = visit(ctx.factor());
        if (ctx.MINUS() != null) {
            if (value instanceof Integer) {
                return -((Integer) value);
            }
            if (value instanceof Double) {
                return -((Double) value);
            }
        }
        return value;
    }

    @Override
    public Object visitFactor(pascalParser.FactorContext ctx) {
        if (ctx.functionDesignator() != null) {
            return visit(ctx.functionDesignator());
        }
        if (ctx.variable() != null) {
            return resolveVariableValue(ctx.variable());
        }
        if (ctx.expression() != null) {
            return visit(ctx.expression());
        }
        if (ctx.unsignedConstant() != null) {
            return visit(ctx.unsignedConstant());
        }
        if (ctx.bool_() != null) {
            return visit(ctx.bool_());
        }
        if (ctx.NOT() != null) {
            Object val = visit(ctx.factor());
            return !toBoolean(val);
        }
        return null;
    }

    @Override
    public Object visitUnsignedConstant(pascalParser.UnsignedConstantContext ctx) {
        if (ctx.unsignedNumber() != null) {
            return visit(ctx.unsignedNumber());
        }
        if (ctx.string() != null) {
            String text = ctx.string().STRING_LITERAL().getText();
            return text.substring(1, text.length() - 1).replace("''", "'");
        }
        if (ctx.NIL() != null) {
            return null;
        }
        return null;
    }

    @Override
    public Object visitUnsignedNumber(pascalParser.UnsignedNumberContext ctx) {
        if (ctx.unsignedInteger() != null) {
            return Integer.parseInt(ctx.unsignedInteger().getText());
        }
        if (ctx.unsignedReal() != null) {
            return Double.parseDouble(ctx.unsignedReal().getText());
        }
        return null;
    }

    @Override
    public Object visitBool_(pascalParser.Bool_Context ctx) {
        return ctx.TRUE() != null;
    }

    private Object evalAdditive(Object left, Object right, String op) {
        String leftType = inferType(left);
        String rightType = inferType(right);
        
        if (op.equalsIgnoreCase("or")) {
            return toBoolean(left) || toBoolean(right);
        }
        
        if (left instanceof String || right instanceof String) {
            if (op.equals("+")) {
                return stringify(left) + stringify(right);
            }
            throw new RuntimeException("Type error: cannot apply " + op + " to strings");
        }
        
        if (leftType.equals("integer") && rightType.equals("integer")) {
            return op.equals("+") ? (Integer) left + (Integer) right : (Integer) left - (Integer) right;
        }
        
        if (!leftType.equals("integer") && !leftType.equals("real")) {
            throw new RuntimeException("Type error: " + leftType + " cannot be used in arithmetic");
        }
        if (!rightType.equals("integer") && !rightType.equals("real")) {
            throw new RuntimeException("Type error: " + rightType + " cannot be used in arithmetic");
        }
        
        double l = toDouble(left);
        double r = toDouble(right);
        return op.equals("+") ? l + r : l - r;
    }

    private Object evalMultiplicative(Object left, Object right, String op) {
        String leftType = inferType(left);
        String rightType = inferType(right);
        
        if (op.equalsIgnoreCase("and")) {
            return toBoolean(left) && toBoolean(right);
        }
        
        if (!leftType.equals("integer") && !leftType.equals("real")) {
            throw new RuntimeException("Type error: " + leftType + " cannot be used in arithmetic");
        }
        if (!rightType.equals("integer") && !rightType.equals("real")) {
            throw new RuntimeException("Type error: " + rightType + " cannot be used in arithmetic");
        }
        
        if (op.equalsIgnoreCase("div")) {
            return toInt(left) / toInt(right);
        }
        if (op.equalsIgnoreCase("mod")) {
            return toInt(left) % toInt(right);
        }
        double l = toDouble(left);
        double r = toDouble(right);
        if (op.equals("*")) {
            return l * r;
        }
        return l / r;
    }

    private Object evalRelational(Object left, Object right, String op) {
        switch (op) {
            case "=":
                return compare(left, right) == 0;
            case "<>":
                return compare(left, right) != 0;
            case "<":
                return compare(left, right) < 0;
            case "<=":
                return compare(left, right) <= 0;
            case ">":
                return compare(left, right) > 0;
            case ">=":
                return compare(left, right) >= 0;
            default:
                return false;
        }
    }

    private int compare(Object left, Object right) {
        if (left instanceof Integer && right instanceof Integer) {
            return Integer.compare((Integer) left, (Integer) right);
        }
        if (left instanceof Double || right instanceof Double) {
            return Double.compare(toDouble(left), toDouble(right));
        }
        return stringify(left).compareTo(stringify(right));
    }

    private boolean toBoolean(Object value) {
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Integer) {
            return (Integer) value != 0;
        }
        if (value instanceof Double) {
            return (Double) value != 0.0;
        }
        return value != null;
    }

    private int toInt(Object value) {
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof Double) {
            return ((Double) value).intValue();
        }
        if (value instanceof Boolean) {
            return (Boolean) value ? 1 : 0;
        }
        if (value instanceof String) {
            return Integer.parseInt((String) value);
        }
        return 0;
    }

    private double toDouble(Object value) {
        if (value instanceof Double) {
            return (Double) value;
        }
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof Boolean) {
            return (Boolean) value ? 1.0 : 0.0;
        }
        if (value instanceof String) {
            return Double.parseDouble((String) value);
        }
        return 0.0;
    }

    private String stringify(Object value) {
        if (value == null) {
            return "nil";
        }
        return String.valueOf(value);
    }

    private void destroyAllInstances() {
        List<Instance> toDestroy = new ArrayList<>(allocatedInstances);
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            destroyInstance(toDestroy.get(i));
        }
    }

    private void destroyInstance(Instance instance) {
        if (instance == null || instance.destroyed) {
            return;
        }
        MethodInfo dtor = instance.classInfo.resolveDestructor();
        if (dtor != null) {
            callMethod(instance, dtor, new ArrayList<>());
        }
        instance.destroyed = true;
        allocatedInstances.remove(instance);
    }

    private class ClassInfo {
        final String name;
        final String parentName;
        final boolean isInterface;
        final Map<String, FieldInfo> fields = new HashMap<>();
        final Map<String, MethodInfo> methods = new HashMap<>();
        MethodInfo constructor;
        MethodInfo destructor;

        ClassInfo(String name, String parentName, boolean isInterface) {
            this.name = name;
            this.parentName = parentName;
            this.isInterface = isInterface;
        }

        FieldInfo resolveField(String name) {
            String key = name.toLowerCase();
            if (fields.containsKey(key)) {
                return fields.get(key);
            }
            if (parentName != null) {
                ClassInfo parent = classes.get(parentName);
                if (parent != null) {
                    return parent.resolveField(name);
                }
            }
            return null;
        }

        MethodInfo resolveMethod(String name) {
            String key = name.toLowerCase();
            if (methods.containsKey(key)) {
                return methods.get(key);
            }
            if (parentName != null) {
                ClassInfo parent = classes.get(parentName);
                if (parent != null) {
                    return parent.resolveMethod(name);
                }
            }
            return null;
        }

        MethodInfo resolveDestructor() {
            if (destructor != null) {
                return destructor;
            }
            if (parentName != null) {
                ClassInfo parent = classes.get(parentName);
                if (parent != null) {
                    return parent.resolveDestructor();
                }
            }
            return null;
        }
    }

    private class FieldInfo {
        final String name;
        final String typeName;
        final Visibility visibility;
        final String declaringClass;

        FieldInfo(String name, String typeName, Visibility visibility, String declaringClass) {
            this.name = name;
            this.typeName = typeName;
            this.visibility = visibility;
            this.declaringClass = declaringClass;
        }
    }

    private class MethodInfo {
        final String name;
        final String declaringClass;
        final boolean isFunction;
        final pascalParser.BlockContext block;
        final String returnType;
        final List<String> paramNames = new ArrayList<>();

        MethodInfo(String name, String declaringClass, boolean isFunction, pascalParser.FormalParameterListContext params, pascalParser.BlockContext block) {
            this(name, declaringClass, isFunction, params, block, null);
        }

        MethodInfo(String name, String declaringClass, boolean isFunction, pascalParser.FormalParameterListContext params, pascalParser.BlockContext block, String returnType) {
            this.name = name;
            this.declaringClass = declaringClass;
            this.isFunction = isFunction;
            this.block = block;
            this.returnType = returnType;
            if (params != null) {
                for (pascalParser.FormalParameterSectionContext section : params.formalParameterSection()) {
                    pascalParser.ParameterGroupContext group = section.parameterGroup();
                    for (pascalParser.IdentifierContext id : group.identifierList().identifier()) {
                        paramNames.add(id.getText());
                    }
                }
            }
        }
    }

    private class Instance {
        final ClassInfo classInfo;
        final Map<String, Object> fields = new HashMap<>();
        boolean destroyed;

        Instance(ClassInfo classInfo) {
            this.classInfo = classInfo;
            initializeFields(classInfo);
        }

        private void initializeFields(ClassInfo info) {
            if (info.parentName != null) {
                ClassInfo parent = classes.get(info.parentName);
                if (parent != null) {
                    initializeFields(parent);
                }
            }
            for (FieldInfo field : info.fields.values()) {
                fields.put(field.name.toLowerCase(), defaultValueForType(field.typeName));
            }
        }
    }

    private enum Visibility {
        PUBLIC,
        PRIVATE
    }

    private String inferType(Object value) {
        if (value instanceof Integer) {
            return "integer";
        }
        if (value instanceof Double) {
            return "real";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof Instance) {
            return ((Instance) value).classInfo.name.toLowerCase();
        }
        if (value == null) {
            return "nil";
        }
        return "unknown";
    }

    private String getVariableType(String name) {
        String key = name.toLowerCase();
        for (Map<String, String> scope : typeScopes) {
            if (scope.containsKey(key)) {
                return scope.get(key);
            }
        }
        return null;
    }

    private boolean isTypeCompatible(String declaredType, String actualType) {
        if (declaredType == null || actualType == null) {
            return true;
        }
        if (declaredType.equals(actualType)) {
            return true;
        }
        if (actualType.equals("nil")) {
            return !declaredType.equals("integer") && !declaredType.equals("boolean");
        }
        if (declaredType.equals("real") && actualType.equals("integer")) {
            return true;
        }
        if (classes.containsKey(declaredType) && classes.containsKey(actualType)) {
            return isSubclass(actualType, declaredType);
        }
        return false;
    }

    private boolean isSubclass(String child, String parent) {
        if (child.equalsIgnoreCase(parent)) {
            return true;
        }
        ClassInfo info = classes.get(child);
        if (info != null && info.parentName != null) {
            return isSubclass(info.parentName.toLowerCase(), parent);
        }
        return false;
    }
}
