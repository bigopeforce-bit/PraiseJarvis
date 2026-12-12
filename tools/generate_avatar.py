import bpy
import addon_utils
import math
import os
import sys
from mathutils import Vector

# Build a fully skinned, articulated, original sci-fi humanoid avatar.
# Usage: blender --background --python tools/generate_avatar.py -- /path/to/model.glb

args = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
out_path = os.path.abspath(args[0] if args else "praisejarvis_armor.glb")

bpy.ops.object.select_all(action="SELECT")
bpy.ops.object.delete(use_global=False)
for datablocks in (bpy.data.meshes, bpy.data.curves, bpy.data.materials, bpy.data.armatures, bpy.data.actions):
    for item in list(datablocks):
        if item.users == 0:
            datablocks.remove(item)

def material(name, color, metallic=0.65, roughness=0.28, emission=None, strength=0.0):
    mat = bpy.data.materials.new(name)
    mat.diffuse_color = (*color, 1.0)
    mat.use_nodes = True
    p = mat.node_tree.nodes.get("Principled BSDF")
    p.inputs["Base Color"].default_value = (*color, 1.0)
    p.inputs["Metallic"].default_value = metallic
    p.inputs["Roughness"].default_value = roughness
    if emission:
        if "Emission Color" in p.inputs:
            p.inputs["Emission Color"].default_value = (*emission, 1.0)
        elif "Emission" in p.inputs:
            p.inputs["Emission"].default_value = (*emission, 1.0)
        if "Emission Strength" in p.inputs:
            p.inputs["Emission Strength"].default_value = strength
    return mat

titanium = material("Obsidian Titanium", (0.025, 0.055, 0.085), 0.82, 0.24)
blue = material("Midnight Blue Ceramic", (0.025, 0.13, 0.22), 0.72, 0.22)
silver = material("Brushed Platinum", (0.42, 0.55, 0.64), 0.88, 0.2)
gold = material("Champagne Gold Alloy", (0.72, 0.36, 0.08), 0.8, 0.23)
black = material("Joint Carbon", (0.008, 0.014, 0.022), 0.35, 0.42)
cyan = material("Arc Reactor Cyan", (0.02, 0.45, 0.65), 0.35, 0.18, (0.03, 0.75, 1.0), 5.0)
red = material("Signal Red", (0.48, 0.025, 0.035), 0.72, 0.24)

# Humanoid skeleton in metres, standing upright on Z.
bones = {
    "root": ((0,0,0.05),(0,0,0.35),None),
    "pelvis": ((0,0,1.48),(0,0,1.82),"root"),
    "spine": ((0,0,1.72),(0,0,2.22),"pelvis"),
    "chest": ((0,0,2.12),(0,0,2.58),"spine"),
    "neck": ((0,0,2.55),(0,0,2.78),"chest"),
    "head": ((0,0,2.73),(0,0,3.18),"neck"),
    "shoulder.L": ((0.36,0,2.48),(0.57,0,2.43),"chest"),
    "upper_arm.L": ((0.55,0,2.43),(0.78,0,1.98),"shoulder.L"),
    "forearm.L": ((0.78,0,1.98),(0.88,0,1.47),"upper_arm.L"),
    "hand.L": ((0.88,0,1.49),(0.91,0,1.20),"forearm.L"),
    "shoulder.R": ((-0.36,0,2.48),(-0.57,0,2.43),"chest"),
    "upper_arm.R": ((-0.55,0,2.43),(-0.78,0,1.98),"shoulder.R"),
    "forearm.R": ((-0.78,0,1.98),(-0.88,0,1.47),"upper_arm.R"),
    "hand.R": ((-0.88,0,1.49),(-0.91,0,1.20),"forearm.R"),
    "thigh.L": ((0.22,0,1.58),(0.25,0,0.92),"pelvis"),
    "shin.L": ((0.25,0,0.94),(0.25,0,0.28),"thigh.L"),
    "foot.L": ((0.25,0,0.32),(0.25,-0.25,0.12),"shin.L"),
    "thigh.R": ((-0.22,0,1.58),(-0.25,0,0.92),"pelvis"),
    "shin.R": ((-0.25,0,0.94),(-0.25,0,0.28),"thigh.R"),
    "foot.R": ((-0.25,0,0.32),(-0.25,-0.25,0.12),"shin.R"),
}
arm_data = bpy.data.armatures.new("PraiseJarvis_Humanoid_Skeleton")
arm = bpy.data.objects.new("PraiseJarvis_Skinned_Rig", arm_data)
bpy.context.collection.objects.link(arm)
bpy.context.view_layer.objects.active = arm
arm.select_set(True)
bpy.ops.object.mode_set(mode="EDIT")
edit = {}
for name, (head, tail, parent) in bones.items():
    b = arm_data.edit_bones.new(name)
    b.head, b.tail = head, tail
    b.use_connect = False
    edit[name] = b
for name, (_, _, parent) in bones.items():
    if parent:
        edit[name].parent = edit[parent]
        edit[name].use_connect = False
bpy.ops.object.mode_set(mode="OBJECT")
arm.show_in_front = True
arm_data.display_type = "OCTAHEDRAL"

def bind(obj, weights):
    obj.parent = arm
    mod = obj.modifiers.new("Deform • PraiseJarvis Skin", "ARMATURE")
    mod.object = arm
    groups = {name: obj.vertex_groups.new(name=name) for name, _ in weights}
    for v in obj.data.vertices:
        for name, weight in weights:
            if weight > 0:
                groups[name].add([v.index], weight, "REPLACE")
    return obj

def add_sphere(name, loc, scale, mat, weights, segments=24, rings=16):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segments, ring_count=rings, location=loc)
    obj = bpy.context.object
    obj.name = name
    obj.scale = scale
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    obj.data.materials.append(mat)
    for poly in obj.data.polygons:
        poly.use_smooth = True
    return bind(obj, weights)

def add_box(name, loc, scale, mat, weights, bevel=0.06):
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=loc)
    obj = bpy.context.object
    obj.name = name
    obj.dimensions = scale
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    obj.data.materials.append(mat)
    if bevel:
        mod = obj.modifiers.new("Machined edge radii", "BEVEL")
        mod.width = bevel
        mod.segments = 3
        bpy.context.view_layer.objects.active = obj
        bpy.ops.object.modifier_apply(modifier=mod.name)
        normal = obj.modifiers.new("Weighted corner normals", "WEIGHTED_NORMAL")
        bpy.ops.object.modifier_apply(modifier=normal.name)
    return bind(obj, weights)

def add_cylinder(name, loc, radius, depth, mat, weights, direction=(0,0,1), vertices=24):
    bpy.ops.mesh.primitive_cylinder_add(vertices=vertices, radius=radius, depth=depth, location=loc)
    obj = bpy.context.object
    obj.name = name
    obj.rotation_mode = "QUATERNION"
    obj.rotation_quaternion = Vector((0,0,1)).rotation_difference(Vector(direction).normalized())
    obj.data.materials.append(mat)
    bevel = obj.modifiers.new("Precision bevel", "BEVEL")
    bevel.width = min(radius * 0.12, 0.035)
    bevel.segments = 2
    bpy.context.view_layer.objects.active = obj
    bpy.ops.object.modifier_apply(modifier=bevel.name)
    normal = obj.modifiers.new("Weighted normals", "WEIGHTED_NORMAL")
    bpy.ops.object.modifier_apply(modifier=normal.name)
    return bind(obj, weights)

# Flexible under-suit and joint volumes use blended skin weights at articulation points.
add_sphere("Torso flexible undersuit", (0,0,2.10), (0.34,0.20,0.53), black, [("spine",0.42),("chest",0.58)])
add_sphere("Pelvis flexible undersuit", (0,0,1.58), (0.31,0.20,0.22), black, [("pelvis",0.72),("spine",0.28)])
add_sphere("Neck joint", (0,0,2.68), (0.14,0.14,0.19), black, [("chest",0.45),("neck",0.45),("head",0.10)])
for side, sign in (("L",1),("R",-1)):
    add_sphere("Shoulder articulation "+side, (sign*0.55,0,2.42), (0.19,0.18,0.20), black, [("shoulder."+side,0.55),("upper_arm."+side,0.45)])
    add_sphere("Elbow articulation "+side, (sign*0.78,0,1.98), (0.135,0.14,0.14), black, [("upper_arm."+side,0.48),("forearm."+side,0.52)])
    add_sphere("Wrist articulation "+side, (sign*0.89,0,1.47), (0.105,0.12,0.11), black, [("forearm."+side,0.45),("hand."+side,0.55)])
    add_sphere("Hip articulation "+side, (sign*0.23,0,1.52), (0.17,0.17,0.17), black, [("pelvis",0.55),("thigh."+side,0.45)])
    add_sphere("Knee articulation "+side, (sign*0.25,0,0.92), (0.14,0.15,0.15), black, [("thigh."+side,0.5),("shin."+side,0.5)])
    add_sphere("Ankle articulation "+side, (sign*0.25,0,0.29), (0.12,0.13,0.12), black, [("shin."+side,0.45),("foot."+side,0.55)])

# Chest, abdomen, pelvis and back armour.
add_box("Thoracic armour core", (0,0,2.25), (0.72,0.39,0.62), titanium, [("chest",1.0)], 0.14)
add_box("Chest centre breastplate", (0,-0.205,2.30), (0.48,0.10,0.39), blue, [("chest",1.0)], 0.10)
add_box("Left pectoral shell", (0.19,-0.235,2.39), (0.31,0.10,0.22), silver, [("chest",1.0)], 0.08)
add_box("Right pectoral shell", (-0.19,-0.235,2.39), (0.31,0.10,0.22), silver, [("chest",1.0)], 0.08)
add_cylinder("Arc reactor outer bezel", (0,-0.292,2.29), 0.13, 0.055, gold, [("chest",1.0)], (0,1,0), 48)
add_cylinder("Arc reactor luminous core", (0,-0.33,2.29), 0.088, 0.035, cyan, [("chest",1.0)], (0,1,0), 48)
for z in (1.98,1.83,1.69):
    add_box("Segmented abdominal plate", (0,-0.19,z), (0.43,0.12,0.105), blue, [("spine",0.72),("pelvis",0.28)], 0.035)
add_box("Pelvic armour", (0,0,1.56), (0.58,0.34,0.28), titanium, [("pelvis",1.0)], 0.09)
add_box("Front hip shield", (0,-0.205,1.55), (0.36,0.10,0.21), gold, [("pelvis",1.0)], 0.05)
add_box("Rear dorsal plate", (0,0.19,2.26), (0.48,0.08,0.52), blue, [("chest",1.0)], 0.08)
for x in (-0.19,0.19):
    add_cylinder("Back cooling port", (x,0.245,2.28), 0.055, 0.04, cyan, [("chest",1.0)], (0,1,0), 24)

# Helmet: layered shell, brow, luminous eye slits and jaw guard.
add_sphere("Helmet crown", (0,0,2.99), (0.245,0.205,0.285), titanium, [("head",1.0)], 32, 24)
add_box("Helmet faceplate", (0,-0.178,2.93), (0.37,0.075,0.29), gold, [("head",1.0)], 0.07)
add_box("Visor dark glass", (0,-0.222,2.99), (0.30,0.025,0.105), black, [("head",1.0)], 0.025)
for x in (-0.105,0.105):
    add_box("Cyan optical eye", (x,-0.24,3.00), (0.075,0.018,0.025), cyan, [("head",1.0)], 0.01)
add_box("Helmet jaw guard", (0,-0.18,2.82), (0.25,0.09,0.10), silver, [("head",1.0)], 0.035)
for x in (-0.255,0.255):
    add_sphere("Helmet side actuator", (x,0,2.96), (0.055,0.13,0.12), gold, [("head",1.0)])

# Arms and hands, with layered shoulder pauldrons, forearm bracers and finger forms.
for side, sign in (("L",1),("R",-1)):
    sh = "shoulder."+side
    ua = "upper_arm."+side
    fa = "forearm."+side
    ha = "hand."+side
    add_sphere("Shoulder pauldron "+side, (sign*0.57,0,2.43), (0.24,0.24,0.20), blue, [(sh,1.0)])
    add_box("Shoulder crest "+side, (sign*0.57,-0.19,2.48), (0.18,0.08,0.12), gold, [(sh,1.0)], 0.04)
    add_sphere("Upper arm armour "+side, (sign*0.68,0,2.20), (0.16,0.17,0.29), titanium, [(ua,1.0)])
    add_box("Bicep inset "+side, (sign*0.68,-0.16,2.19), (0.10,0.035,0.24), silver, [(ua,1.0)], 0.025)
    add_sphere("Forearm bracer "+side, (sign*0.83,0,1.73), (0.16,0.17,0.28), blue, [(fa,1.0)])
    add_box("Forearm gold rail "+side, (sign*0.83,-0.155,1.74), (0.055,0.035,0.32), gold, [(fa,1.0)], 0.02)
    add_cylinder("Wrist cuff "+side, (sign*0.89,0,1.49), 0.125, 0.09, silver, [(ha,0.55),(fa,0.45)], (0,0,1))
    add_sphere("Armoured palm "+side, (sign*0.91,-0.015,1.31), (0.13,0.10,0.15), titanium, [(ha,1.0)])
    for finger in range(4):
        x = sign*(0.82 + finger*0.055)
        add_box("Finger segment "+side+" "+str(finger), (x,-0.04,1.19), (0.038,0.075,0.12), silver, [(ha,1.0)], 0.014)
    add_box("Thumb "+side, (sign*1.02,-0.02,1.30), (0.07,0.075,0.14), gold, [(ha,1.0)], 0.02)

# Legs: articulated thigh shells, knee guards, shin armour and boots.
for side, sign in (("L",1),("R",-1)):
    th = "thigh."+side
    sh = "shin."+side
    ft = "foot."+side
    add_sphere("Thigh armour "+side, (sign*0.24,0,1.25), (0.205,0.205,0.37), titanium, [(th,1.0)])
    add_box("Thigh front plate "+side, (sign*0.24,-0.19,1.27), (0.22,0.075,0.36), blue, [(th,1.0)], 0.055)
    add_box("Thigh gold stripe "+side, (sign*0.24,-0.235,1.27), (0.035,0.02,0.26), gold, [(th,1.0)], 0.01)
    add_sphere("Knee guard "+side, (sign*0.25,-0.04,0.92), (0.17,0.18,0.17), silver, [("thigh."+side,0.5),("shin."+side,0.5)])
    add_sphere("Shin greave "+side, (sign*0.25,0,0.60), (0.17,0.18,0.30), blue, [(sh,1.0)])
    add_box("Shin front armour "+side, (sign*0.25,-0.17,0.60), (0.19,0.07,0.35), titanium, [(sh,1.0)], 0.05)
    add_cylinder("Ankle ring "+side, (sign*0.25,0,0.30), 0.13, 0.09, gold, [(sh,0.5),(ft,0.5)])
    add_box("Armoured boot "+side, (sign*0.25,-0.11,0.17), (0.25,0.42,0.20), titanium, [(ft,1.0)], 0.055)
    add_box("Boot toe cap "+side, (sign*0.25,-0.31,0.20), (0.22,0.12,0.10), silver, [(ft,1.0)], 0.035)
    add_box("Boot sole "+side, (sign*0.25,-0.12,0.075), (0.27,0.45,0.045), black, [(ft,1.0)], 0.015)

# Small luminous status accents on shoulders and forearms.
for side, sign in (("L",1),("R",-1)):
    add_box("Shoulder status light "+side, (sign*0.57,-0.245,2.42), (0.075,0.02,0.035), cyan, [("shoulder."+side,1.0)], 0.01)
    add_box("Forearm status light "+side, (sign*0.83,-0.18,1.83), (0.06,0.02,0.035), cyan, [("forearm."+side,1.0)], 0.01)

# Create four looping animation clips with keyed articulated bones.
def make_action(name, frame_keys):
    action = bpy.data.actions.new(name)
    arm.animation_data_create()
    arm.animation_data.action = action
    for frame, pose in frame_keys:
        for bone_name, rotation in pose.items():
            pb = arm.pose.bones.get(bone_name)
            if pb:
                pb.rotation_mode = "XYZ"
                pb.rotation_euler = rotation
                pb.keyframe_insert(data_path="rotation_euler", frame=frame, group=bone_name)
    first_frame = min(f for f,_ in frame_keys)
    last_frame = max(f for f,_ in frame_keys)
    track = arm.animation_data.nla_tracks.new()
    track.name = name
    strip = track.strips.new(name, int(first_frame), action)
    strip.action_frame_start = first_frame
    strip.action_frame_end = last_frame
    arm.animation_data.action = None

zero = (0.0,0.0,0.0)
make_action("JARVIS_Idle_Animation", [
    (1, {"chest":zero,"head":zero}),
    (24, {"chest":(0.012,0,0),"head":(0,0.018,0)}),
    (48, {"chest":zero,"head":zero}),
])
make_action("JARVIS_Listening_Animation", [
    (1, {"head":(-0.025,0,0),"upper_arm.L":zero,"upper_arm.R":zero}),
    (18, {"head":(0.04,0.035,0),"upper_arm.L":(-0.08,0,0),"upper_arm.R":(-0.08,0,0)}),
    (36, {"head":(-0.025,0,0),"upper_arm.L":zero,"upper_arm.R":zero}),
])
make_action("JARVIS_Thinking_Animation", [
    (1, {"head":(0,0,0),"upper_arm.R":zero}),
    (18, {"head":(0.11,0.10,0),"upper_arm.R":(-0.25,0.0,-0.18),"forearm.R":(-0.35,0,0)}),
    (36, {"head":(0,0,0),"upper_arm.R":zero,"forearm.R":zero}),
])
make_action("JARVIS_Speaking_Animation", [
    (1, {"head":zero,"chest":zero}),
    (8, {"head":(0.015,0,0),"chest":(0.015,0,0)}),
    (16, {"head":(-0.012,0,0),"chest":zero}),
    (24, {"head":zero,"chest":(0.012,0,0)}),
])

# Merge armour pieces into one skinned draw mesh while retaining material slots and bone weights.
mesh_objects = [obj for obj in bpy.context.scene.objects if obj.type == "MESH"]
bpy.ops.object.select_all(action="DESELECT")
for obj in mesh_objects:
    obj.select_set(True)
bpy.context.view_layer.objects.active = mesh_objects[0]
bpy.ops.object.join()
bpy.context.object.name = "PraiseJarvis_Skinned_Armor_Mesh"

# Export mesh + real armature skinning + named NLA animation clips.
addon_utils.enable("io_scene_gltf2", default_set=True, persistent=True)
bpy.ops.object.select_all(action="DESELECT")
arm.select_set(True)
bpy.context.object.select_set(True)
bpy.context.view_layer.objects.active = arm
bpy.ops.export_scene.gltf(
    filepath=out_path,
    export_format="GLB",
    export_animations=True,
    export_nla_strips=True,
    export_skins=True,
    export_materials="EXPORT",
    export_yup=True,
)
print("PraiseJarvis skinned humanoid exported:", out_path)
