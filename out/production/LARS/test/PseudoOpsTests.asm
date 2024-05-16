.data
fibs: .word 0 : 12
size: .word 12
 .text
 li $t0,-4          #加载有符号数
 li $t1,0x00000f0f  #加载无符号数
 li $t2,0x0f0f0f0f  #加载32位立即数
 
 la $t3($t0)   #将t0中的地址加载到t3中
 la $t4,-4          #将有符号立即数看作一个地址加载到t4中
 la $t5,0x00000f0f  #将无符号立即数看作一个地址加载到t5中
 la $t6,0x0f0f0f0f  #将32位立即数看作一个地址加载到t6中
 la $t7,size        #将size的地址加载到t7中
 la $t8,fibs        #将fibs的地址加载到t8中
 la $t3,3($t3)       #将t3的地址加3
 la $t5,3($t5)   #将t5的地址加上立即数的地址
 la $a2,fibs($t1) #将fibs的地址和$t1存储的地址相加，结果放a2中
 la $a3,fibs+0x00000010 #将fibs的地址加上一个地址后放入a2中
 la $a4,fibs+0x00000100($t1)#将fibs的地址加上4再加t1
 
 li $t7,1
 st.w $t7,($t8)   #将t7寄存器中的数据储存到t8的地址中 t8中是fibs第一个地址
 st.w $t7,-256    #将t7寄存器中的数据存储到-256对应的地址中
 #st.w $t7,8    #将t7寄存器中的数据存储到256对应的地址中
 st.w $t7,0x10010004 #将t7寄存器中的数据储存到fibs第二个地址中
 st.w $t7,8($t8)   #将t7寄存器中的数据储存到fibs第三个地址中
 st.w $t7,0x00001000($t8)
 li $t7,2
 st.w $t7,fibs
 la $t8,0x00001004
 st.w $t7,fibs($t8)
 st.w $t7,fibs+0x00001008
 st.w $t7,fibs+0x00000008($t8)
 
 
 la $t8,fibs        #将fibs的地址加载到t8中
 ld.w $t0,($t8)  #将t8地址处的值赋给t0
 ld.w $t1,-256   #将-256对应的地址中数据赋给t1
 #lw $t2,256
 ld.w $t3,0x10010000
 ld.w $t4,4($t8)
 ld.w $t5,0x10010030($zero)
 ld.w $t6,fibs
 la $t0,4
 ld.w $t7,fibs($t0)
 ld.w $t8,fibs + 4
 ld.w $x,fibs+4($t0)
