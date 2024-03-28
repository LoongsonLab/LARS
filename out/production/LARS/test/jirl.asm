addi.w $t0,$zero,-4
addi.w $t1,$zero,4
jirl $a2,$t1,55
mul.w $t2,$t0,$t1
and $t3,$t0,$t1
or $t4,$t0,$t1
addi.w $t0,$t0,3
blt $t0,$t1,2
