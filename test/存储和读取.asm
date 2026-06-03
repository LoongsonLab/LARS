.data 
	arrays:
	.word 0:2

.text
	la $a0,arrays     #将数组的地址加载到a0
	addi.w $t0,$t0,1  #设置t0的初值t0 = 1
	addi.w $t1,$t1,2  #设置t1的初值t1 = 2
	
	st.w $t0,$a0,0    #将t0中的值存储到arrays[0]中
	st.w $t1,$a0,4    #将t0中的值存储到arrays[1]中
	
	ld.w $t2,$a0,0    #将arrays[0]中的值加载到t2中 t2 = 1  
	ld.w $t3,$a0,4	  #将arrays[1]中的值加载到t3中 t3 = 2
