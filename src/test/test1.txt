program Test1;

type
  Person = class
  public
    age: integer;
    constructor Create(a: integer);
  end;

constructor Person.Create(a: integer);
begin
  age := a;
end;

var
  p: Person;

begin
  p := Person.Create(25);
  writeln(p.age);
end.
