program Test5;

type
  Point = class
  public
    x: integer;
    y: integer;
    constructor Create(px: integer; py: integer);
    procedure Print;
  end;

  Line = class
  public
    startPoint: Point;
    endPoint: Point;
    constructor Create(x1: integer; y1: integer; x2: integer; y2: integer);
    procedure Print;
  end;

constructor Point.Create(px: integer; py: integer);
begin
  x := px;
  y := py;
end;

procedure Point.Print;
begin
  writeln('(', x, ', ', y, ')');
end;

constructor Line.Create(x1: integer; y1: integer; x2: integer; y2: integer);
begin
  startPoint := Point.Create(x1, y1);
  endPoint := Point.Create(x2, y2);
end;

procedure Line.Print;
begin
  startPoint.Print();
  endPoint.Print();
end;

var
  l: Line;

begin
  l := Line.Create(0, 0, 10, 20);
  l.Print();
end.
