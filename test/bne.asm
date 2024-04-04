addi.w $t0,$zero,10
addi.w $t1,$zero,5
loop:

bne $t0,$t1,2
mul.w $t2,$t0,$t1
and $t3,$t0,$t1
add.w $t0,$t0,$t1
bne $t0,$t1,loop
