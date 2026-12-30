"""Disposable colored boxes for renderer checks. No artwork is read or exported."""
import json, struct, zlib
from pathlib import Path
folder = Path("run/client/config/sectorfall/rigs")
folder.mkdir(parents=True,exist_ok=True)

def chunk(kind,data):
    return struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data))

for role,color in [("trooper",b"\x30\x98\xb0"),("droid",b"\xee\x88\x19")]:
    png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",8,8,8,2,0,0,0))
    png+=chunk(b"IDAT",zlib.compress((b"\0"+color*8)*8))+chunk(b"IEND",b"")
    (folder/(role+".png")).write_bytes(png)
    bones=[]
    def joint(name,parent,x,y,z,w=0,h=0):
        bone=dict(name=name,pivot=[x,y,z],cubes=[])
        if parent: bone["parent"]=parent
        if w:
            uv={face:dict(uv=[0,0],uv_size=[8,8]) for face in "up down north south east west".split()}
            bone["cubes"].append(dict(origin=[x-w/2,y-h,z-w/2],size=[w,h,w],uv=uv))
            # Synthetic small details to exercise distance filtering.
            for i in range(8):
                bone["cubes"].append(dict(origin=[x+(i-4)*.18,y-.3,z-w/2-.08],size=[.12,.12,.12],uv=uv))
        bones.append(bone)
    joint("root",None,0,0,0)
    joint("pelvis","root",0,15,0,4,1)
    joint("torso","pelvis",0,25,0,6,10)
    if role=="trooper":
        joint("head","torso",0,30,0,5,5)
    else:
        joint("neck","torso",0,27,0,2,2)
        joint("head","neck",0,32,0,5,5)
    for side,s in [("left",1),("right",-1)]:
        joint(side+"_arm","torso",s*4,25,0,2,6)
        joint(side+"_forearm",side+"_arm",s*4,19,0,2,6)
        joint(side+"_hand",side+"_forearm",s*4,13,0,2,1)
        joint(side+"_leg","pelvis",s*2,15,0,3,7)
        joint(side+"_shin",side+"_leg",s*2,8,0,3,6)
        joint(side+"_foot",side+"_shin",s*2,2,0,3,2)
        if role=="trooper":
            joint(side+"_pauldron",side+"_arm",s*4,25,0,2.6,1)
            joint(side+"_kneepad",side+"_shin",s*2,8,-1,1,1)
        else:
            for i,digit in enumerate(("index","outer","thumb")):
                joint(side+"_"+digit,side+"_hand",s*4,12,(i-1)*.4,.25,.6)
                joint(side+"_"+digit+"_tip",side+"_"+digit,s*4,11.4,(i-1)*.4,.2,.25)
    joint("weapon_socket","right_hand",-4,12,0)
    (folder/(role+".geo.json")).write_text(json.dumps({"minecraft:geometry":[dict(description=dict(texture_width=8,texture_height=8),bones=bones)]}))
    (folder/(role+".animation.json")).write_text(json.dumps(dict(animations=dict(dummy=dict(bones=dict(torso=dict(rotation=[0,4,0])))))))

    # Independent box-only V6 variant. Left half is reserved for a 64 x 64 skin.
    name=role+"6"
    texture=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",128,64,8,2,0,0,0))
    row=b"\0"+b"\xaa\xa3\x93"*64+color*32+b"\x44\x58\x68"*32
    texture+=chunk(b"IDAT",zlib.compress(row*64))+chunk(b"IEND",b"")
    (folder/(name+".png")).write_bytes(texture)
    skin=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",64,64,8,2,0,0,0))
    skin+=chunk(b"IDAT",zlib.compress((b"\0"+b"\x91\xad\xc7"*64)*64))+chunk(b"IEND",b"")
    (folder/(name+".skin.png")).write_bytes(skin)

    def skin_uv(label):
        # Six faces cut from a regular 64px skin. Limbs use the appropriate half of each strip.
        left=label.startswith("left")
        part=label.split("_")[-1]
        if label=="head":
            x,y,w,h,d=0,0,8,8,8
        elif part in ("arm","forearm","hand"):
            x,y,w,h,d=(32 if left else 40),(48 if left else 16),4,12,4
        elif part in ("leg","shin","foot"):
            x,y,w,h,d=(16 if left else 0),(48 if left else 16),4,12,4
        else:
            x,y,w,h,d=16,16,8,12,4
        start=6 if part in ("forearm","shin") else 10 if part in ("hand","foot") else 0
        rows=6 if part in ("arm","leg") else 4 if part in ("forearm","shin") else 2 if part in ("hand","foot") else h
        return {face:dict(uv=[u,v],uv_size=[a,b]) for face,u,v,a,b in [
            ("up",x+d,y,w,d),("down",x+d+w,y,w,d),
            ("north",x+d,y+d+start,w,rows),("south",x+2*d+w,y+d+start,w,rows),
            ("east",x,y+d+start,d,rows),("west",x+d+w,y+d+start,d,rows)]}

    def tile(u):
        return {face:dict(uv=[u,0],uv_size=[4,4]) for face in "up down north south east west".split()}
    for bone in bones:
        cubes=bone["cubes"]
        if not cubes:
            continue
        label=bone["name"]
        layer="armor" if label.endswith(("pauldron","kneepad")) else "body"
        for j,cube in enumerate(cubes):
            cube.update(sectorfall_layer=layer,sectorfall_keep=(j==0),uv=skin_uv(label) if layer=="body" else tile(96))
        if layer!="body":
            continue
        base=cubes[0]
        x,y,z=base["origin"]
        w,h,d=base["size"]
        if label in ("head","torso") or label.endswith(("_arm","_leg","_shin","_forearm")):
            equip="helmet" if label=="head" else "armor"
            cubes.append(dict(origin=[x-.09,y-.09,z-.09],size=[w+.18,h+.18,d+.18],uv=tile(64),
                              sectorfall_layer=equip,sectorfall_keep=True))
            for j in range(8):
                cubes.append(dict(origin=[x+.25*j,y+.12,z-.38],size=[.26,.26,.26],uv=tile(96),sectorfall_layer=equip))
    description=dict(texture_width=128,texture_height=64,sectorfall_format=6)
    (folder/(name+".geo.json")).write_text(json.dumps({"minecraft:geometry":[dict(description=description,bones=bones)]}))
    (folder/(name+".animation.json")).write_text(json.dumps(dict(animations=dict(dummy=dict(bones=dict(torso=dict(rotation=[0,4,0])))))))

# Missing and malformed input are isolated from all valid generated fixtures.
invalid = Path("run/client/fixture-invalid")
invalid.mkdir(parents=True,exist_ok=True)
(invalid/"trooper.geo.json").write_text("{}")
