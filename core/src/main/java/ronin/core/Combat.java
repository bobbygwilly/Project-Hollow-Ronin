package ronin.core;

import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Independent, fixed tick combat rules. No game or rendering dependencies. */
public final class Combat {
    public record Attack(String id,String name,int phase,int windup,int active,int recovery,double range,double damage,double travel,double lift,double spin,String staffMode,double staffTravel) {
        public Attack {
            if (id.isBlank() || phase<1 || phase>4 || windup<1 || active<1 || recovery<1 || range<=0 || damage<=0 || travel<0 || lift<0 ||
                staffTravel<0 || !Set.of("remote","hover","recall","return").contains(staffMode) || !Double.isFinite(range+damage+travel+lift+spin+staffTravel)) throw new IllegalArgumentException("Invalid attack: "+id);
        }
        public int duration(){return windup+active+recovery;}
        public boolean activeAt(int tick){return tick>=windup && tick<windup+active;}
    }
    public static List<Attack> load(InputStream input) throws IOException {
        var list=new ArrayList<Attack>();
        try(var r=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8))){
            r.readLine(); String s;
            while((s=r.readLine())!=null){
                if(s.isBlank()) continue;
                var v=s.split(",",-1);
                if(v.length!=13) throw new IOException("Malformed attack: "+s);
                list.add(new Attack(v[0],v[1],Integer.parseInt(v[2]),Integer.parseInt(v[3]),Integer.parseInt(v[4]),Integer.parseInt(v[5]),
                  Double.parseDouble(v[6]),Double.parseDouble(v[7]),Double.parseDouble(v[8]),Double.parseDouble(v[9]),Double.parseDouble(v[10]),v[11],Double.parseDouble(v[12])));
            }
        }
        if(list.isEmpty() || list.stream().noneMatch(a->a.phase==1)) throw new IOException("Phase one needs an attack");
        if(list.stream().map(Attack::id).distinct().count()!=list.size()) throw new IOException("Duplicate attack ID");
        return List.copyOf(list);
    }
    private static double clamp(double n){return Math.max(0,Math.min(1,n));}
    private static double smooth(double n){n=clamp(n);return n*n*(3-2*n);}
    public record Origin(double x,double z){}
    /** Hit origin in attack-local coordinates, matching the preview's staff motion. */
    public static Origin origin(Attack a,int tick){
        double p=clamp((tick-a.windup*.42)/(a.windup*.58+a.active));
        double x=a.travel*smooth(p), u=clamp((double)tick/a.windup), v=clamp((double)(tick-a.windup)/a.active), r=clamp((double)(tick-a.windup-a.active)/a.recovery);
        if(a.staffMode.equals("remote")) return new Origin(-.9+(a.staffTravel+.9)*smooth(u)+(x-.9-a.staffTravel)*smooth(r),.65*(1-smooth(u))+.65*smooth(r));
        if(a.staffMode.equals("return")) return new Origin(-.9+(a.staffTravel+.9)*smooth(u)+(x-.75-a.staffTravel)*smooth(v)-.15*smooth(r),.65*(1-smooth(u))+.65*smooth(r));
        return new Origin(x,0);
    }
    public record Damage(double applied, boolean transitioned, boolean defeated){}
    public static final class Fight {
        public final double maxHealth, perHitCap;
        private double health;
        private int phase=1, transition=0,tick=0;
        private Attack attack;
        private String previous="";
        private final Set<UUID> struck=new HashSet<>();
        private final List<Attack> attacks;
        private final Random rng;
        public Fight(double maxHealth,double perHitCap,List<Attack> attacks,long seed){
            if(!Double.isFinite(maxHealth)||!Double.isFinite(perHitCap)||maxHealth<=0||perHitCap<=0) throw new IllegalArgumentException();
            this.maxHealth=maxHealth;this.health=maxHealth;this.perHitCap=perHitCap;this.attacks=List.copyOf(attacks);rng=new Random(seed);
        }
        public double health(){return health;} public int phase(){return phase;} public int transition(){return transition;}
        public int attackTick(){return tick;} public Attack attack(){return attack;}
        public boolean defeated(){return health<=0;}
        public boolean exposed(){return attack!=null&&tick>=attack.windup+attack.active;}
        public Damage receive(double amount){
            if(!Double.isFinite(amount)||amount<=0||transition>0||defeated())return new Damage(0,false,defeated());
            double floor=maxHealth*(4-phase)/4.0;
            double actual=Math.min(Math.min(amount,perHitCap),Math.max(0,health-floor));
            health-=actual;
            boolean shifted=phase<4&&health<=floor;
            if(shifted){phase++;transition=50;attack=null;tick=0;struck.clear();}
            return new Damage(actual,shifted,defeated());
        }
        public void restore(double hp,int savedPhase,int remainingTransition){
            phase=Math.max(1,Math.min(4,savedPhase));double floor=maxHealth*(4-phase)/4.0;double ceiling=maxHealth*(5-phase)/4.0;
            health=Math.max(floor,Math.min(ceiling,Double.isFinite(hp)?hp:ceiling));
            transition=Math.max(0,Math.min(50,remainingTransition));attack=null;tick=0;struck.clear();
        }
        /** Call once each server tick. Distance is blocks. Avoid immediate repeat where possible. */
        public void advance(double distance){
            if(defeated())return;
            if(transition>0){transition--;return;}
            if(attack!=null){if(++tick>=attack.duration()){previous=attack.id;attack=null;tick=0;}return;}
            var valid=attacks.stream().filter(a->a.phase<=phase&&distance<=a.range+a.travel+a.staffTravel&&distance>=0).toList();
            if(valid.isEmpty())return;
            var fresh=valid.stream().filter(a->!a.id.equals(previous)).toList();if(!fresh.isEmpty())valid=fresh;
            attack=valid.get(rng.nextInt(valid.size()));struck.clear();tick=0;
        }
        /** Test using attack-local target coordinates relative to attack start. */
        public boolean hitAt(UUID target,double forward,double lateral){if(attack==null)return false;var o=origin(attack,tick);return hit(target,Math.hypot(forward-o.x,lateral-o.z));}
        /** A target can take damage only once during the active interval. Distance from the damage origin. */
        public boolean hit(UUID target,double distance){
            return !defeated()&&attack!=null&&attack.activeAt(tick)&&distance>=0&&distance<=attack.range&&struck.add(target);
        }
    }
}
