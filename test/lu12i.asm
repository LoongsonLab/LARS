lu12i.w $t0,4095
#t0 = 00fff000 correct

lu12i.w $t0,30950
#t0 = 078e6000 correct

lu12i.w $t0,524287(上限,转成2进制为0111 1111 1111 1111 1111)
#t0 = 7ffff000 correct