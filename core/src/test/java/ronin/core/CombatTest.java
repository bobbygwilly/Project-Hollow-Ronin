package ronin.core;
import java.nio.file.*;
import java.util.*;
public class CombatTest {
  static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
  public static void main(String[] args)throws Exception{
    var a=Combat.load(Files.newInputStream(Path.of(args[0])));
    var f=new Combat.Fight(400,1000,a,4);
    for(int p=1;p<=4;p++){
      var d=f.receive(999999);check(d.applied()==100,"gate "+p);
      if(p<4){check(f.phase()==p+1&&d.transitioned(),"transition");check(f.receive(1).applied()==0,"invulnerability");
        for(int i=0;i<50;i++)f.advance(2);}
    }
    check(f.defeated(),"defeat");
    f=new Combat.Fight(400,30,a,4);check(f.receive(999999).applied()==30,"cap");
    check(f.receive(Double.NaN).applied()==0,"nonfinite");
    f.advance(100);check(f.attack()==null,"out of range");
    f.advance(2);check(f.attack()!=null,"select");var id=UUID.randomUUID();
    check(!f.hit(id,2),"windup");for(int i=0;i<f.attack().windup();i++)f.advance(2);
    check(!f.hit(id,100),"range");check(f.hit(id,2),"active");check(!f.hit(id,2),"no double hit");
    check(f.hit(UUID.randomUUID(),2),"multiplayer independent");
    while(f.attack()!=null)f.advance(2);check(!f.hit(id,2),"recovery complete");
    f.restore(200,3,10);check(f.health()==200&&f.phase()==3&&f.transition()==10,"persist");
    var sweep=a.stream().filter(x->x.id().equals("sweep")).findFirst().orElseThrow();
    var start=Combat.origin(sweep,0);var active=Combat.origin(sweep,sweep.windup());
    check(start.x()<0&&Math.abs(active.x()-sweep.staffTravel())<.001,"remote staff origin");
    var remoteFight=new Combat.Fight(400,30,List.of(sweep),7);remoteFight.advance(4);
    for(int i=0;i<sweep.windup();i++)remoteFight.advance(4);
    check(!remoteFight.hitAt(UUID.randomUUID(),0,0),"boss origin not remote hit");
    check(remoteFight.hitAt(UUID.randomUUID(),4,0),"remote target hit");
    System.out.println("PASS: remote staff origin and attack-local hit test");
    System.out.println("PASS: phase gates, transition lock, cap, invalid damage, range, active frames, once per target, multiplayer, restore.");
  }
}
