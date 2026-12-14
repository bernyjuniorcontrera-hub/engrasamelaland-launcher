$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:white_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.0550f,0.0000f,-0.1100f],scale:[0.1100f,0.0400f,0.2200f]}}
$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:black_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.0440f,0.0400f,-0.0030f],scale:[0.0880f,0.0030f,0.0060f]}}
$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:black_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.0435f,0.0400f,-0.0985f],scale:[0.0210f,0.0030f,0.0210f]}}
$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:black_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0.0225f,0.0400f,-0.0325f],scale:[0.0210f,0.0030f,0.0210f]}}
$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:black_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.0435f,0.0400f,0.0115f],scale:[0.0210f,0.0030f,0.0210f]}}
$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:black_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.0105f,0.0400f,0.0445f],scale:[0.0210f,0.0030f,0.0210f]}}
$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta2b3"],teleport_duration:3,Rotation:[$(yaw)f,$(pitch)f],block_state:{Name:"minecraft:black_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0.0225f,0.0400f,0.0775f],scale:[0.0210f,0.0030f,0.0210f]}}
$summon interaction ~ ~$(iy) ~ {Tags:["dom","dom_i","dom_fm","ta2b3","dom_new"],width:$(iw)f,height:$(ih)f}
$scoreboard players set @e[tag=dom_new] dom_s $(s)
scoreboard players set @e[tag=dom_new] dom_a 2
scoreboard players set @e[tag=dom_new] dom_b 3
tag @e[tag=dom_new] remove dom_new
