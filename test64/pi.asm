.data #初始化数据
	s:.float 4.0
	one:.float 1.0
	cnt:.float 100000.0
	pi:.word 0:1
.text
	li.w $t1,100000
	#加载正方形的面积到f3
	la $t0,s
	fld.s $f3,$t0,0
	la $t0,one
	fld.s $f11,$t0,0
	la $t0,cnt
	fld.s $f4,$t0,0
	
loop:	#循环随机获取X,Y数据
	li.w $a7,43
	syscall 0
	fadd.s $f1,$f0,$f31
	syscall 0
	fmul.s $f1,$f1,$f1
	fmul.s $f0,$f0,$f0
	fadd.s $f2,$f0,$f1	#f2存放X^2+Y^2
	fcmp.clt.s $fcc0,$f2,$f11
	bcnez $fcc0,add
	
	#add函数返回位置
ret:	
	addi.w $t2,$t2,1
	bne $t1,$t2,loop
	#得到结果
	fdiv.s $f0,$f10,$f4
	fmul.s $f0,$f0,$f3
	la $t1,pi
	fst.s $f0,$t1,0
	b out

	#在圆形内部就+1
add:
	fadd.s $f10,$f10,$f11
	b ret
	
out:	#结束程序，输出pi#
	li.w $a7,2
	fmov.s $f12,$f0
	syscall 0
