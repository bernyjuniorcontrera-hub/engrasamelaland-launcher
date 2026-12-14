$summon block_display ~ ~ ~ {Tags:["dom","dom_fv","ta$(a)b$(b)"],Rotation:[$(yaw)f,0f],block_state:{Name:"minecraft:white_concrete"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.0550f,0.0000f,-0.1100f],scale:[0.1100f,0.0400f,0.2200f]}}
$summon interaction ~ ~ ~ {Tags:["dom","dom_i","dom_fm","dom_pozo","ta$(a)b$(b)","dom_new"],width:0.2f,height:0.06f}
scoreboard players set @e[tag=dom_new] dom_s 0
$scoreboard players set @e[tag=dom_new] dom_a $(a)
$scoreboard players set @e[tag=dom_new] dom_b $(b)
tag @e[tag=dom_new] remove dom_new
