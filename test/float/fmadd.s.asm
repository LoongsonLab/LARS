# 用于测试fmadd类指令
.data
	f1:.float 12.5
	f2:.float 2.0
	f3:.float 3.0

.text
	la $t1,f1
	la $t2,f2
	la $t3,f3
	fld.s $f1,$t1,0
	fcvt.d.s $f0,$f1
	fld.s $f2,$t2,0
	fld.s $f3,$t3,0
	fmadd.s $f4,$f1,$f2,$f3
