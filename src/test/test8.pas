program Test8;

var
  x: integer;
  y: string;
  z: boolean;

begin
  writeln('Test: Type Checking');
  writeln('');
  
  { Valid assignments }
  writeln('Valid assignments:');
  x := 42;
  writeln('x := 42;  OK - ', x);
  
  y := 'hello';
  writeln('y := hello;  OK - ', y);
  
  z := true;
  writeln('z := true;  OK - ', z);
  
  writeln('');
  writeln('Attempting invalid assignments (will error)...');
  
  { These will cause type errors }
  x := 'invalid';       { Error: cannot assign string to integer }
  // y := 42;              { Error: cannot assign integer to string }
  // z := 3.14;            { Error: cannot assign real to boolean }
  
end.
