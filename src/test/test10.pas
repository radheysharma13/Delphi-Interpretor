program Test10;

type
  IDrawable = interface
    procedure Draw;
    function GetColor: string;
  end;

  Circle = class(IDrawable)
  public
    color: string;
    constructor Create(c: string);
    procedure Draw;
    function GetColor: string;
  end;

constructor Circle.Create(c: string);
begin
  color := c;
end;

procedure Circle.Draw;
begin
  writeln('Drawing a circle');
end;

function Circle.GetColor: string;
begin
  GetColor := color;
end;

var
  c: Circle;

begin
  c := Circle.Create('Red');
  c.Draw();
  writeln(c.GetColor());
end.
