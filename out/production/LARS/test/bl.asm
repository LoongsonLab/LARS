addi.w $t0,$zero,6
addi.w $t1,$zero,5
bl 3
mul.w $t2,$t0,$t1
and $t3,$t0,$t1
or $t4,$t0,$t1
addi.w $t0,$t0,3
bge $t0,$t1,-3
