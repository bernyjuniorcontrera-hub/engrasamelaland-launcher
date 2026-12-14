scoreboard players operation #lider dom = #salidor dom
execute if score #modo dom matches 1 if score #p1 dom < #p3 dom run scoreboard players set #lider dom 1
execute if score #modo dom matches 1 if score #p3 dom < #p1 dom run scoreboard players set #lider dom 3
execute if score #modo dom matches 0 if score #pA dom < #pB dom if score #p1 dom <= #p3 dom run scoreboard players set #lider dom 1
execute if score #modo dom matches 0 if score #pA dom < #pB dom if score #p3 dom < #p1 dom run scoreboard players set #lider dom 3
execute if score #modo dom matches 0 if score #pB dom < #pA dom if score #p2 dom <= #p4 dom run scoreboard players set #lider dom 2
execute if score #modo dom matches 0 if score #pB dom < #pA dom if score #p4 dom < #p2 dom run scoreboard players set #lider dom 4
