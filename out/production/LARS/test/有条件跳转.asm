.text 
addi.w $t0,$t0,1   #设置t0的初值t0 = 1
addi.w $t1,$t1,1   #设置t1的初值t1 = 1
beq $t0,$t1,part1  #t0和t1相等就跳转到part1

part3:
	addi.w $t0,$t0,3    #t0 = t0 + 3 = 5
	bne $t0,$t1,exit1  #t0和t1不相等就跳转到exit1
	
part1:	
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 2
	bge $t0,$t1,part2   #如果t0大于t1就跳转到part2
	
part2:
	addi.w $t1,$t1,2    #t1 = t1 + 2 = 3
	blt $t0,$t1,part3    #如果t0小于t1就跳转到part3
	
exit1:
