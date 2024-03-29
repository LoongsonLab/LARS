sub.w $t1,$t2,$t3
#t2 = 00000001
#t3 = 00000002
#t1 = ffffffff   correct

#t2 = 00000004
#t3 = 00000009
#t1 = fffffffb   correct

#t2 = 00abccba
#t3 = 000bcca0
#t1 = 00a0001a   correct

#t2 = 0000afca
#t3 = 0000facf
#t1 = ffffb4fb   correct