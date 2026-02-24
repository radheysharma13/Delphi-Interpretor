program Test3;

var
  x: integer;
  y: string;

begin
  writeln('Test: read vs readln');
  writeln('');
  
  writeln('Enter two numbers separated by space (e.g., "42 100"):');
  read(x);
  read(y);
  writeln('read(x) got: ', x);
  writeln('read(y) got: ', y);
  readLn(unused);  { Clear the rest of the line }
  
  writeln('');
  writeln('Now enter a full line of text:');
  readln(y);
  writeln('readln(y) got: ', y);
  
end.
