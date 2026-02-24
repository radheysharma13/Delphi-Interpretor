program Test6;

type
  Resource = class
  public
    name: string;
    constructor Create(n: string);
    destructor Destroy;
  end;

constructor Resource.Create(n: string);
begin
  name := n;
end;

destructor Resource.Destroy;
begin
  writeln('Destroying: ', name);
end;

var
  r: Resource;

begin
  r := Resource.Create('FileHandle');
  writeln(r.name);
end.
