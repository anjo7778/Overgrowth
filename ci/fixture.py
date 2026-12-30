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
