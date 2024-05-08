.text 
addi.w $t0,$t0,1   #设置t0的初值t0 = 1
addi.w $t1,$t1,1   #设置t1的初值t1 = 1
b part1            #跳转到part1

part3:
	addi.w $t0,$t0,3    #t0 = t0 + 3 = 5
	b exit1             #跳转到exit1
	
part2:
	addi.w $t1,$t1,2    #t1 = t1 + 2 = 3
	jirl $t2,$ra,0      #返回part1  
	
part1:	
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 2
	bl part2
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 3
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 4
exit1:
