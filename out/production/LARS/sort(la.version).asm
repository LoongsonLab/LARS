.data
	arrays:.word 0:12
.text

	la $a6,arrays #加载地址到a6

getLength:
	li.w $a7,5 #读取数组长度
	syscall 0
	move $t0,$a0
	li.w $a2 0 #设置计时器初始值
	move $a3 $a6 #设置偏移量初始值

getNumber:
	beq $a2,$t0,deliverParam #如果读取完成 就进入排序
	li.w $a7,5 #读取数据
	syscall 0
	st.w $a0,$a3,0 #将数组存储到内存中
	
	addi.w $a3,$a3,4 #偏移量+4
	addi.w $a2,$a2,1 #计数+1
	b getNumber #循环

deliverParam:
	move $a0,$a6
	move $a1,$t0
	b sort
	

#s0==i
#s1==j
#s2==v 地址初始值
#s3==Length
sort:   
	 addi.w $sp,$sp, -20      # make room on stack for 5 registers
         st.w $ra,  $sp,16        # save $ra on stack
         st.w $s3,  $sp,12        # save $s3 on stack
         st.w $s2,  $sp,8         # save $s2 on stack
         st.w $s1,  $sp,4         # save $s1 on stack
         st.w $s0,  $sp,0        # save $s0 on stack

	
 	 move $s2, $a0           # save $a0 into $s2
         move $s3, $a1           # save $a1 into $s3
         li.w $s0, 0            # i = 0
for1tst: 
	#第一层循环
	 slt  $t0, $s0, $s3      # $t0 = 0 if $s0 ≥ $s3 (i ≥ n)
         beq  $t0, $zero, exit1	  # go to exit1 if $s0 ≥ $s3 (i ≥ n)
         
         addi.w $s1, $s0, -1      # j = i – 1
         
         #记录当前的key=array[i]
         slli.w $t5,$s0,2   #将i*4,计算偏移量
         add.w $t6,$t5,$s2  #计算偏移后的地址
         ld.w $t7,$t6,0     #将地址中的数据加载到t7中
         
for2tst: 
	#第二层循环
	 slti $t0, $s1, 0        # $t0 = 1 if $s1 < 0 (j < 0)
         bne  $t0, $zero, exit2  # go to exit2 if $s1 < 0 (j < 0)
         slli.w  $t1, $s1, 2        # $t1 = j * 4
         add.w  $t2, $s2, $t1      # $t2 = v + (j * 4)
         ld.w   $t3, $t2,0        # $t3 = v[j]
         ld.w  $t4, $t2,4        # $t4 = v[j + 1]
         slt  $t0, $t4, $t3      # $t0 = 0 if $t4 ≥ $t3
         beq  $t0, $zero, exit2  # go to exit2 if $t4 ≥ $t3
         bl  swap                # call swap procedure
         addi.w $s1, $s1, -1       # j –= 1
         b    for2tst            # jump to test of inner loop
         
swap:        
	 st.w $t3,$t2,4
	 st.w $t4,$t2,0
	 jr $ra

exit2:   
	addi.w $s0, $s0, 1        # i += 1
	
	#array[j+1]=key
	 slli.w $t5,$s1,2
	 add.w $t5,$t5,$s2
	 st.w $t7,$t5,4
         b    for1tst            # jump to test of outer loop
exit1:  
	#还原现场
         ld.w $s0, $sp,0        # restore $s0 from stack
         ld.w $s1, $sp,4         # restore $s1 from stack
         ld.w $s2, $sp,8          # restore $s2 from stack
         ld.w $s3, $sp,12          # restore $s3 from stack
         ld.w $ra, $sp,16           # restore $ra from stack
         addi.w $sp,$sp, 20       # restore stack pointer
         jr $ra               # return to calling routine
