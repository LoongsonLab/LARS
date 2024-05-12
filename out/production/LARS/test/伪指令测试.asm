.data
fibs: .word 0 : 12
 .text
 li $t0,-4            #加载有符号数   t0 = 0xfffffffc
 li $t1,0x00000f0f    #加载无符号数   t1 = 0x00000f0f
 li $t2,0x0f0f0f0f    #加载32位立即数 t2 = 0x0f0f0f0f
 
 la $t3($t0)         #将t0中的地址加载到t3中             t3= 0xfffffffc
 la $t4,-4           #将有符号立即数看作一个地址加载到t4中 t4 = 0xfffffffc
 la $t5,0x0f0f0f0f   #将32位立即数看作一个地址加载到t5中  t5 = 0x0f0f0f0f
 la $t6,fibs         #将fibs的地址加载到t6中            t6 = 0x10010000
 
 st.w $t0,($t6)   #将t0寄存器中的数据储存到t6的地址中 t6中是fibs第一个地址  fibs[0] = 0xfffffffc
 st.w $t0,-256    #将t0寄存器中的数据存储到-256对应的地址中               (-256) = 0xfffffffc
 st.w $t1,0x10010004 #将t1寄存器中的数据储存到fibs第二个地址中            fibs[1] = 0x00000f0f
 st.w $t2,8($t6)   #将t7寄存器中的数据储存到fibs第三个地址中              fibs[2] = 0x0f0f0f0f

 ld.w $a0,($t6)       #将fibs[0]地址处的值赋给a0           a0 = 0xfffffffc
 ld.w $a1,-256        #将-256对应的地址中数据赋给a1         a1 = 0xfffffffc
 ld.w $a2,4($t6)      #将fibs[1]中的值赋给a2              a2 = 0x00000f0f
