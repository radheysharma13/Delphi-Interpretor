program Test7;

type
  BankAccount = class
  private
    pin: string;
  public
    balance: integer;
    constructor Create(p: string; b: integer);
    procedure SetPin(p: string);
    function GetPin: string;
  end;

constructor BankAccount.Create(p: string; b: integer);
begin
  pin := p;
  balance := b;
end;

procedure BankAccount.SetPin(p: string);
begin
  pin := p;
end;

function BankAccount.GetPin: string;
begin
  GetPin := pin;
end;

var
  acct: BankAccount;
  pin: string;
begin
  acct := BankAccount.Create('1234', 500);
  writeln('Initial Balance: ', acct.balance);
  acct.balance := acct.balance + 250;
  writeln('New Balance: ', acct.balance);
  // writeln('PIN: ', acct.pin); { Error: cannot access private field }
  writeln('PIN: ', acct.GetPin());
  WriteLn('Set a new PIN: ');
  ReadLn(pin);
  acct.SetPin(pin);
  writeln('New PIN: ', acct.GetPin());
end.
