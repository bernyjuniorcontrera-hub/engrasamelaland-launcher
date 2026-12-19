# Zona sin dragones: cuadro de 600x600 bloques centrado en el spawn (-47, -113).
# Los dragones salvajes que entren se mandan 500 bloques hacia afuera. Los domados (con dueno) se ignoran.
execute as @e[type=#engrasa:dragones,x=-347,y=-64,z=-413,dx=600,dy=420,dz=600] unless data entity @s Owner at @s facing -47 ~ -113 run tp @s ^ ^ ^-500
schedule function engrasa:zona/proteger 20t replace
