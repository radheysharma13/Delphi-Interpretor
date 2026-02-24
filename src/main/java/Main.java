import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.DiagnosticErrorListener;
import org.antlr.v4.runtime.tree.ParseTree;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Usage: java Main <file.pas>");
            System.exit(1);
        }

        String filename = args[0];
        if (!filename.endsWith(".pas")) {
            System.err.println("Error: File must have .pas extension. Got: " + filename);
            System.exit(1);
        }

        pascalLexer lexer = new pascalLexer(CharStreams.fromFileName(filename));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        pascalParser parser = new pascalParser(tokens);
        parser.removeErrorListeners();
        parser.addErrorListener(new DiagnosticErrorListener());

        ParseTree tree = parser.program();
        DelphiInterpreter interpreter = new DelphiInterpreter();
        interpreter.interpret((pascalParser.ProgramContext) tree);
    }
}
