.data
	f1:.word 0x7F800001
	f2:.word 0x7F801000
	f3:.word 0x7FC00003
.text
	la $t1,f1
	la $t2,f2
	la $t3,f3
	fld.s $f0,$t1,0
	fld.s $f1,$t2,0
	fld.s $f2,$t3,0
	fmadd.s $f3,$f0,$f1,$f2
