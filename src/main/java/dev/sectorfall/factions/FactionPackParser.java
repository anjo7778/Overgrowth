package dev.sectorfall.factions;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import dev.sectorfall.factions.FactionPack.*;

/** Line-based pack reader. The format is documented in FACTIONS-V04.md. */
public final class FactionPackParser {
    public static FactionPack read(Path file) throws IOException {
        return parse(file.toString(),Files.readString(file));
    }

    public static FactionPack parse(String source,String text) {
        if(text.startsWith("\uFEFF"))text=text.substring(1);
        String pack=null;
        var requires=new LinkedHashSet<String>();
        var definitions=new ArrayList<Definition>();
        int number=0;
        for(var raw:text.split("\\R",-1)) {
            number++;
            var line=raw.strip();
            if(line.isEmpty() || line.startsWith("#"))continue;
            try {
                var tokens=line.split("\\s+");
                if(tokens.length<2)throw new IllegalArgumentException("Expected kind and ID");
                var id=FactionPack.checkId(tokens[1]);
                var fields=new Fields(tokens);
                if(tokens[0].equals("pack")) {
                    if(pack!=null)throw new IllegalArgumentException("Second pack line");
                    pack=id;
                } else {
                    if(pack==null)throw new IllegalArgumentException("First entry must be pack");
                    if(tokens[0].equals("requires"))requires.add(id);
                    else definitions.add(definition(tokens[0],id,fields));
                }
                fields.finish();
            } catch(IllegalArgumentException error) {
                throw new PackException(source+":"+number+": "+error.getMessage(),error);
            }
        }
        if(pack==null)throw new PackException(source+": missing pack line");
        return new FactionPack(pack,requires,definitions);
    }

    private static Definition definition(String kind,String id,Fields f) {
        return switch(kind) {
            case "treatment"->new Treatment(id,switch(f.need("kind")) {
                case "injury"->TreatmentKind.INJURY;
                case "repair"->TreatmentKind.REPAIR;
                default->throw new IllegalArgumentException("Treatment kind must be injury or repair");
            },switch(f.need("recoverable")) {
                case "true"->true;
                case "false"->false;
                default->throw new IllegalArgumentException("recoverable must be true or false");
            });
            case "equipment"->new Equipment(id,f.need("slot"));
            case "loadout"->new Loadout(id,f.amounts("items"));
            case "role"->new Role(id,f.name(),f.ids("caps"));
            case "unit"->new Unit(id,f.need("role"),f.need("loadout"),f.need("treatment"),f.ids("caps"));
            case "faction"->new Faction(id,f.name(),Integer.parseInt(f.need("size")),
                    f.amounts("limits"),f.amounts("roster"));
            case "squad"->new Squad(id,f.need("faction"),f.amounts("units"));
            default->throw new IllegalArgumentException("Unknown kind: "+kind);
        };
    }

    private static final class Fields {
        private final Map<String,String> values=new LinkedHashMap<>();

        Fields(String[] tokens) {
            for(int i=2;i<tokens.length;i++) {
                int split=tokens[i].indexOf('=');
                if(split<1)throw new IllegalArgumentException("Expected key=value: "+tokens[i]);
                if(values.put(tokens[i].substring(0,split),tokens[i].substring(split+1))!=null)
                    throw new IllegalArgumentException("Repeated field: "+tokens[i].substring(0,split));
            }
        }

        String need(String key) {
            var value=values.remove(key);
            if(value==null || value.isEmpty())throw new IllegalArgumentException("Missing field: "+key);
            return value;
        }

        String name() { return need("name").replace('_',' '); }

        Set<String> ids(String key) {
            return values.containsKey(key)?new LinkedHashSet<>(List.of(need(key).split(",",-1))):Set.of();
        }

        Map<String,Integer> amounts(String key) {
            var result=new LinkedHashMap<String,Integer>();
            for(var item:need(key).split(",",-1)) {
                int split=item.indexOf('*');
                if(split<1)throw new IllegalArgumentException("Expected id*number: "+item);
                if(result.put(item.substring(0,split),Integer.parseInt(item.substring(split+1)))!=null)
                    throw new IllegalArgumentException("Repeated entry: "+item.substring(0,split));
            }
            return result;
        }

        void finish() {
            if(!values.isEmpty())throw new IllegalArgumentException("Unknown fields: "+values.keySet());
        }
    }

    private FactionPackParser(){}
}
