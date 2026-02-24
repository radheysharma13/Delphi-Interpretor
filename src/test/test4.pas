program Test4;

type
  Calculator = class
  public
    value: integer;
    constructor Create(v: integer);
    procedure Add(x: integer);
    function GetValue: integer;
  end;

constructor Calculator.Create(v: integer);
begin
  value := v;
end;

procedure Calculator.Add(x: integer);
begin
  value := value + x;
end;

function Calculator.GetValue: integer;
begin
  GetValue := value;
end;

var
  c: Calculator;

begin
  c := Calculator.Create(10);
  c.Add(5);
  writeln(c.GetValue());
end.
