.data
	
	d2:.double 2.0
	
	d4:.double -3.0

.text
	#读取的时候读高字节所在位置
	la $t1,d2
	fld.d $f0,$t1,0
	la $t1,d4
	fld.d $f1,$t1,0
	fadd.d $f2,$f1,$f0
	fst.d $f0,$t1,8
	
