package ronin.mod;

import net.neoforged.fml.common.Mod;
import ronin.core.Combat;
import java.util.List;
import java.io.IOException;

@Mod("hollow_ronin")
public final class HollowRonin {
    public static final List<Combat.Attack> ATTACKS = readAttacks();
    private static List<Combat.Attack> readAttacks(){
        try(var input=HollowRonin.class.getResourceAsStream("/attacks.csv")){
            if(input==null) throw new IllegalStateException("Missing attacks.csv");
            return Combat.load(input);
        }catch(IOException e){throw new IllegalStateException("Invalid attack data",e);}
    }
    public HollowRonin() { /* Entity registration and server adapter next milestone. */ }
}
