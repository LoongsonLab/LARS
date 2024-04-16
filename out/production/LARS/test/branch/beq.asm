
nop
beq $sp,$t1,loop
nop
move $t1,$sp
beq $sp,$t1,loop
nop
nop
li $t1,0
loop:
beq $sp,$t1,1
nop
nop
beq $sp,$t1,-5
nop
nop
nop
nop
nop
beq $sp,$t1,1000
nop
nop
#beq $sp,$t1,100000
nop
nop
bne $sp,$t1,loop1
nop
loop1:
nop
nop
blt $sp,$t1,loop2
nop
loop2:
nop
bge $sp,$t1,loop3
nop
loop3:
nop
bltu $sp,$t1,loop4
nop
loop4:
#bgeu $sp,$t1,loop4
