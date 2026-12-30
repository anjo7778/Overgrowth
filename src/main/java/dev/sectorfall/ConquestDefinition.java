package dev.sectorfall;

import java.util.*;

/** A two-side field definition. No display strings, engine entities, weapons or rendering types. */
public record ConquestDefinition(Team first, Team second, List<Point> points) {
    public record Role(String id, int playerLimit) {
        public Role {
            if(id==null || id.isBlank() || playerLimit<1)throw new IllegalArgumentException("Invalid role");
        }
    }

    public record Team(String id, List<Role> roles) {
        public Team {
            roles=List.copyOf(roles);
            if(id==null || id.isBlank() || roles.isEmpty())throw new IllegalArgumentException("Invalid team");
            var seen=new HashSet<String>();
            for(var role:roles)if(!seen.add(role.id()))throw new IllegalArgumentException("Duplicate role");
        }

        public String botRole(int sequence) { return roles.get(Math.floorMod(sequence,roles.size())).id(); }

        int limit(String role) {
            for(var r:roles)if(r.id().equals(role))return r.playerLimit();
            return 0;
        }
    }

    /** Owner 0 is neutral, 1 is first, 2 is second. Positions are relative to the field origin. */
    public record Point(String id,int x,int z,int initialOwner) {
        public Point {
            if(id==null || id.isBlank() || initialOwner<0 || initialOwner>2)
                throw new IllegalArgumentException("Invalid point");
        }
    }

    public ConquestDefinition {
        points=List.copyOf(points);
        if(first.id().equals(second.id()) || points.isEmpty() || points.size()>31)
            throw new IllegalArgumentException("Expected different sides and 1 to 31 points");
        var seen=new HashSet<String>();
        for(var point:points)if(!seen.add(point.id()))throw new IllegalArgumentException("Duplicate point");
    }

    public Team team(int side) {
        return switch(side){
            case 0->first;
            case 1->second;
            default->throw new IllegalArgumentException("Unknown team");
        };
    }
}
