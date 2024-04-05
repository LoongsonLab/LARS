la $t1,0x00400008
jirl $a2,$t1,2
nop
nop
nop
nop
mul.w $t2,$t0,$t1
and $t3,$t0,$t1
or $t4,$t0,$t1
addi.w $t0,$t0,3
jirl $zero,$zero,loop
nop
nop
loop:
nop
jirl $zero,$zero,1000
jirl $zero,$zero,10000
jirl $zero,$zero,1000
nop

