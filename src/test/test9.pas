program Test9;

type
  Animal = class
  public
    name: string;
    constructor Create(n: string);
    procedure Speak;
  end;

  Dog = class(Animal)
  public
    breed: string;
    constructor Create(n: string; b: string);
    procedure Bark;
  end;

constructor Animal.Create(n: string);
begin
  name := n;
end;

procedure Animal.Speak;
begin
  writeln('Animal: ', name);
end;

constructor Dog.Create(n: string; b: string);
begin
  name := n;
  breed := b;
end;

procedure Dog.Bark;
begin
  writeln('Woof! I am ', name, ' the ', breed);
end;

var
  d: Dog;

begin
  d := Dog.Create('Rex', 'Labrador');
  d.Speak();
  d.Bark();
end.
