   package lars.loongarch.hardware;

import lars.Globals;
import lars.ProgramStatement;
import lars.Settings;
import lars.loongarch.instructions.Instruction;
import lars.simulator.Exceptions;
import lars.tools.DigitalLabSim;
import lars.util.Binary;

   import java.util.*;
	
	/*
Copyright (c) 2003-2009,  Pete Sanderson and Kenneth Vollmar

Developed by Pete Sanderson (psanderson@otterbein.edu)
and Kenneth Vollmar (kenvollmar@missouristate.edu)

Permission is hereby granted, free of charge, to any person obtaining 
a copy of this software and associated documentation files (the 
"Software"), to deal in the Software without restriction, including 
without limitation the rights to use, copy, modify, merge, publish, 
distribute, sublicense, and/or sell copies of the Software, and to 
permit persons to whom the Software is furnished to do so, subject 
to the following conditions:

The above copyright notice and this permission notice shall be 
included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, 
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF 
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. 
IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR 
ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF 
CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION 
WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

(MIT license, http://www.opensource.org/licenses/mit-license.html)
 */

   /**
    * Represents LoongArch memory.  Different segments are represented by different data structs.
    *
    * @author Pete Sanderson
    * @version August 2003
    */

   /////////////////////////////////////////////////////////////////////
   // NOTE: This implementation is purely big-endian.  LoongArch can handle either one.
   /////////////////////////////////////////////////////////////////////

       public class Memory extends Observable  {

       /** base address for (user) text segment: 0x00400000 **/
         public static long textBaseAddress = MemoryConfigurations.getDefaultTextBaseAddress(); //0x00400000;
       /** base address for (user) data segment: 0x10000000 **/
         public static long dataSegmentBaseAddress = MemoryConfigurations.getDefaultDataSegmentBaseAddress(); //0x10000000;
       /** base address for .extern directive: 0x10000000 **/
         public static long externBaseAddress = MemoryConfigurations.getDefaultExternBaseAddress(); //0x10000000;
       /** base address for storing globals **/
         // public static int globalPointer = MemoryConfigurations.getDefaultGlobalPointer(); //0x10008000;
       /** base address for storage of non-global static data in data segment: 0x10010000 (from SPIM) **/
         public static long dataBaseAddress = MemoryConfigurations.getDefaultDataBaseAddress(); //0x10010000; // from SPIM not LoongArch
       /** base address for heap: 0x10040000 (I think from SPIM not LoongArch) **/
         public static long heapBaseAddress = MemoryConfigurations.getDefaultHeapBaseAddress(); //0x10040000; // I think from SPIM not LoongArch
       /** starting address for stack: 0x7fffeffc (this is from SPIM not LoongArch) **/
         public static long stackPointer = MemoryConfigurations.getDefaultStackPointer(); //0x7fffeffc;
       /** base address for stack: 0x7ffffffc (this is mine - start of highest word below kernel space) **/
         public static long stackBaseAddress = MemoryConfigurations.getDefaultStackBaseAddress(); //0x7ffffffc;
       /** highest address accessible in user (not kernel) mode. **/
         public static long userHighAddress = MemoryConfigurations.getDefaultUserHighAddress(); //0x7fffffff;
       /** kernel boundary.  Only OS can access this or higher address **/
         public static long kernelBaseAddress = MemoryConfigurations.getDefaultKernelBaseAddress(); //0x80000000;
       /** base address for kernel text segment: 0x80000000 **/
         public static long kernelTextBaseAddress = MemoryConfigurations.getDefaultKernelTextBaseAddress(); //0x80000000;
       /** starting address for exception handlers: 0x80000180 **/
         public static long exceptionHandlerAddress = MemoryConfigurations.getDefaultExceptionHandlerAddress(); //0x80000180;
       /** base address for kernel data segment: 0x90000000 **/
         public static long kernelDataBaseAddress = MemoryConfigurations.getDefaultKernelDataBaseAddress(); //0x90000000;
       /** starting address for memory mapped I/O: 0xffff0000 (-65536) **/
         public static long memoryMapBaseAddress = MemoryConfigurations.getDefaultMemoryMapBaseAddress(); //0xffff0000;
       /** highest address acessible in kernel mode. **/
         public static long kernelHighAddress = MemoryConfigurations.getDefaultKernelHighAddress(); //0xffffffff;

       // 最近一次内存写操作的信息，供外部（例如 Web 前端）定位发生变化的地址。
       public static long lastWriteAddress = -1;
       public static int  lastWriteLength  = 0;
       /** 当前（或上次暂停前）正在执行的那条指令的地址；由 Simulator 主循环在取指后写入。assemble/初始化 PC 时置为 -1。 */
       public static volatile long lastExecutedInstructionAddress = -1;

       /** LoongArch word length in bytes. **/
       // NOTE:  Much of the code is hardwired for 4 byte words.  Refactoring this is low priority.
         public static final int WORD_LENGTH_BYTES = 4;
          /** Constant representing byte order of each memory word.  Little-endian means lowest
              numbered byte is right most [3][2][1][0]. */
         public static final boolean LITTLE_ENDIAN = true;
          /** Constant representing byte order of each memory word.  Big-endian means lowest
              numbered byte is left most [0][1][2][3]. */
         public static final boolean BIG_ENDIAN = false;
          /** Current setting for endian (default LITTLE_ENDIAN) **/
         private static boolean byteOrder = LITTLE_ENDIAN;

         public static long heapAddress;

       // Memory will maintain a collection of observables.  Each one is associated
       // with a specific memory address or address range, and each will have at least
       // one observer registered with it.  When memory access is made, make sure only
       // observables associated with that address send notices to their observers.
       // This assures that observers are not bombarded with notices from memory
       // addresses they do not care about.
       //
       // Would like a tree-like implementation, but that is complicated by this fact:
       // key for insertion into the tree would be based on Comparable using both low
       // and high end of address range, but retrieval from the tree has to be based
       // on target address being ANYWHERE IN THE RANGE (not an exact key match).

         Collection observables = getNewMemoryObserversCollection();

       // The data segment is allocated in blocks of 1024 ints (4096 bytes).  Each block is
       // referenced by a "block table" entry, and the table has 1024 entries.  The capacity
       // is thus 1024 entries * 4096 bytes = 4 MB.  Should be enough to cover most
       // programs!!  Beyond that it would go to an "indirect" block (similar to Unix i-nodes),
       // which is not implemented.
       //
       // Although this scheme is an array of arrays, it is relatively space-efficient since
       // only the table is created initially. A 4096-byte block is not allocated until a value
       // is written to an address within it.  Thus most small programs will use only 8K bytes
       // of space (the table plus one block).  The index into both arrays is easily computed
       // from the address; access time is constant.
       //
       // SPIM stores statically allocated data (following first .data directive) starting
       // at location 0x10010000.  This is the first Data Segment word beyond the reach of $gp
       // used in conjunction with signed 16 bit immediate offset.  $gp has value 0x10008000
       // and with the signed 16 bit offset can reach from 0x10008000 - 0xFFFF = 0x10000000
       // (Data Segment base) to 0x10008000 + 0x7FFF = 0x1000FFFF (the byte preceding 0x10010000).
       //
       // Using my scheme, 0x10010000 falls at the beginning of the 17'th block -- table entry 16.
       // SPIM uses a heap base address of 0x10040000 which is not part of the LoongArch specification.
       // (I don't have a reference for that offhand...)  Using my scheme, 0x10040000 falls at
       // the start of the 65'th block -- table entry 64.  That leaves (1024-64) * 4096 = 3,932,160
       // bytes of space available without going indirect.

         private static final int BLOCK_LENGTH_WORDS = 1024;  // allocated blocksize 1024 ints == 4K bytes
         private static final int BLOCK_TABLE_LENGTH = 1024; // Each entry of table points to a block.
         private int[][] dataBlockTable;
         private int[][] kernelDataBlockTable;

       // The stack is modeled similarly to the data segment.  It cannot share the same
       // data structure because the stack base address is very large.  To store it in the
       // same data structure would require implementation of indirect blocks, which has not
       // been realized.  So the stack gets its own table of blocks using the same dimensions
       // and allocation scheme used for data segment.
       //
       // The other major difference is the stack grows DOWNWARD from its base address, not
       // upward.  I.e., the stack base is the largest stack address. This turns the whole
       // scheme for translating memory address to block-offset on its head!  The simplest
       // solution is to calculate relative address (offset from base) by subtracting the
       // desired address from the stack base address (rather than subtracting base address
       // from desired address).  Thus as the address gets smaller the offset gets larger.
       // Everything else works the same, so it shares some private helper methods with
       // data segment algorithms.

         private int[][] stackBlockTable;

       // Memory mapped I/O is simulated with a separate table using the same structure and
       // logic as data segment.  Memory is allocated in 4K byte blocks.  But since MMIO
       // address range is limited to 0xffff0000 to 0xfffffffc, there are only 64K bytes
       // total.  Thus there will be a maximum of 16 blocks, and I suspect never more than
       // one since only the first few addresses are typically used.  The only exception
       // may be a rogue program generating such addresses in a loop.  Note that the
       // MMIO addresses are interpreted by Java as negative numbers since it does not
       // have unsigned types.  As long as the absolute address is correctly translated
       // into a table offset, this is of no concern.

         private static final int MMIO_TABLE_LENGTH = 16; // Each entry of table points to a 4K block.
         private int[][] memoryMapBlockTable;

       // I use a similar scheme for storing instructions.  LoongArch text segment ranges from
       // 0x00400000 all the way to data segment (0x10000000) a range of about 250 MB!  So
       // I'll provide table of blocks with similar capacity.  This differs from data segment
       // somewhat in that the block entries do not contain int's, but instead contain
       // references to ProgramStatement objects.

         private static final int TEXT_BLOCK_LENGTH_WORDS = 1024;  // allocated blocksize 1024 ints == 4K bytes
         private static final int TEXT_BLOCK_TABLE_LENGTH = 1024; // Each entry of table points to a block.
         private ProgramStatement[][] textBlockTable;
         private ProgramStatement[][] kernelTextBlockTable;

       // Set "top" address boundary to go with each "base" address.  This determines permissable
       // address range for user program.  Currently limit is 4MB, or 1024 * 1024 * 4 bytes based
       // on the table structures described above (except memory mapped IO, limited to 64KB by range).

         public static long dataSegmentLimitAddress = dataSegmentBaseAddress +
                                                                   BLOCK_LENGTH_WORDS * BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES;
         public static long textLimitAddress        = textBaseAddress +
                                                                   TEXT_BLOCK_LENGTH_WORDS * TEXT_BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES;
         public static long kernelDataSegmentLimitAddress = kernelDataBaseAddress +
                                                                   BLOCK_LENGTH_WORDS * BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES;
         public static long kernelTextLimitAddress  = kernelTextBaseAddress +
                                                                   TEXT_BLOCK_LENGTH_WORDS * TEXT_BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES;
         public static long stackLimitAddress       = stackBaseAddress -
                                                                   BLOCK_LENGTH_WORDS * BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES;
         public static long memoryMapLimitAddress   = memoryMapBaseAddress +
                                                          BLOCK_LENGTH_WORDS * MMIO_TABLE_LENGTH * WORD_LENGTH_BYTES;
       // This will be a Singleton class, only one instance is ever created.  Since I know the
       // Memory object is always needed, I'll go ahead and create it at the time of class loading.
       // (greedy rather than lazy instantiation).  The constructor is private and getInstance()
       // always returns this instance.

         private static Memory uniqueMemoryInstance = new Memory();

       /**
        * Web 多用户会话：非 null 时 {@link #getInstance()} 返回本会话独占的内存对象，
        * 桌面默认实例仍保留在 {@link #uniqueMemoryInstance}，卸载会话后恢复。
        */
         private static volatile Memory webSessionMemoryOverride = null;

       /*
        * Private constructor for Memory.  Separate data structures for text and data segments.
        **/
          private Memory() {
            initialize();
         }

        /**
         * 为 Web 执行会话分配一块与全局桌面实例隔离的内存（新对象，需自行 {@link #clear}）。
         */
          public static Memory allocateForWebExecutionSession() {
            return new Memory();
         }

        /**
         * 将后续 {@link #getInstance()} 定向到指定会话内存；传 null 表示恢复为桌面单例。
         */
          public static void setWebSessionMemoryOverride(Memory mem) {
            webSessionMemoryOverride = mem;
         }

        /**
         * Returns the unique Memory instance, which becomes in essence global.
          */

          public static Memory getInstance() {
            Memory w = webSessionMemoryOverride;
            return w != null ? w : uniqueMemoryInstance;
         }

          /**
           * Explicitly clear the contents of memory.  Typically done at start of assembly.
           */

          public void clear() {
            setConfiguration();
            initialize();
         }

        /**
        * Sets current memory configuration for simulated LoongArch.  Configuration is
        * collection of memory segment addresses. e.g. text segment starting at
        * address 0x00400000.  Configuration can be modified starting with LARS 3.7.
        */

          public static void setConfiguration() {
            textBaseAddress = MemoryConfigurations.getCurrentConfiguration().getTextBaseAddress(); //0x00400000;
            dataSegmentBaseAddress = MemoryConfigurations.getCurrentConfiguration().getDataSegmentBaseAddress(); //0x10000000;

            externBaseAddress = MemoryConfigurations.getCurrentConfiguration().getExternBaseAddress(); //0x10000000;

            // globalPointer = MemoryConfigurations.getCurrentConfiguration().getGlobalPointer(); //0x10008000;
            dataBaseAddress = MemoryConfigurations.getCurrentConfiguration().getDataBaseAddress(); //0x10010000; // from SPIM not LoongArch
            heapBaseAddress = MemoryConfigurations.getCurrentConfiguration().getHeapBaseAddress(); //0x10040000; // I think from SPIM not LoongArch
            stackPointer = MemoryConfigurations.getCurrentConfiguration().getStackPointer(); //0x7fffeffc;
            stackBaseAddress = MemoryConfigurations.getCurrentConfiguration().getStackBaseAddress(); //0x7ffffffc;
            userHighAddress = MemoryConfigurations.getCurrentConfiguration().getUserHighAddress(); //0x7fffffff;
            kernelBaseAddress = MemoryConfigurations.getCurrentConfiguration().getKernelBaseAddress(); //0x80000000;
            kernelTextBaseAddress = MemoryConfigurations.getCurrentConfiguration().getKernelTextBaseAddress(); //0x80000000;
            exceptionHandlerAddress = MemoryConfigurations.getCurrentConfiguration().getExceptionHandlerAddress(); //0x80000180;
            kernelDataBaseAddress = MemoryConfigurations.getCurrentConfiguration().getKernelDataBaseAddress(); //0x90000000;
            memoryMapBaseAddress = MemoryConfigurations.getCurrentConfiguration().getMemoryMapBaseAddress(); //0xffff0000;
            kernelHighAddress = MemoryConfigurations.getCurrentConfiguration().getKernelHighAddress(); //0xffffffff;
            dataSegmentLimitAddress = Math.min(MemoryConfigurations.getCurrentConfiguration().getDataSegmentLimitAddress(),
                                         dataSegmentBaseAddress +
                                                 BLOCK_LENGTH_WORDS * BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES);
            textLimitAddress        = Math.min(MemoryConfigurations.getCurrentConfiguration().getTextLimitAddress(),
                                         textBaseAddress +
                                                 TEXT_BLOCK_LENGTH_WORDS * TEXT_BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES);
            kernelDataSegmentLimitAddress = Math.min(MemoryConfigurations.getCurrentConfiguration().getKernelDataSegmentLimitAddress(),
                                         kernelDataBaseAddress +
                                                 BLOCK_LENGTH_WORDS * BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES);
            kernelTextLimitAddress  = Math.min(MemoryConfigurations.getCurrentConfiguration().getKernelTextLimitAddress(),
                                         kernelTextBaseAddress +
                                                 TEXT_BLOCK_LENGTH_WORDS * TEXT_BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES);
            stackLimitAddress       = Math.max(MemoryConfigurations.getCurrentConfiguration().getStackLimitAddress(),
                                         stackBaseAddress -
                                                 BLOCK_LENGTH_WORDS * BLOCK_TABLE_LENGTH * WORD_LENGTH_BYTES);
            memoryMapLimitAddress   = Math.min(MemoryConfigurations.getCurrentConfiguration().getMemoryMapLimitAddress(),
                                         memoryMapBaseAddress +
                                          BLOCK_LENGTH_WORDS * MMIO_TABLE_LENGTH * WORD_LENGTH_BYTES);
         /*	System.out.println("dataSegmentLimitAddress "+Binary.intToHexString(dataSegmentLimitAddress));
             System.out.println("textLimitAddress "+Binary.intToHexString(textLimitAddress));
             System.out.println("kernelDataSegmentLimitAddress "+Binary.intToHexString(kernelDataSegmentLimitAddress));
             System.out.println("kernelTextLimitAddress "+Binary.intToHexString(kernelTextLimitAddress));
             System.out.println("stackLimitAddress "+Binary.intToHexString(stackLimitAddress));
             System.out.println("memoryMapLimitAddress "+Binary.intToHexString(memoryMapLimitAddress));
         */
         }


       /**
        *  Determine whether the current memory configuration has a maximum address that can be stored
        *  in 16 bits.
        *  @return true if maximum address can be stored in 16 bits or less, false otherwise
        */
          public boolean usingCompactMemoryConfiguration() {
            return (kernelHighAddress & 0x00007fff) == kernelHighAddress;
         }



          private void initialize() {
            heapAddress = heapBaseAddress;
            textBlockTable  = new ProgramStatement[TEXT_BLOCK_TABLE_LENGTH][];
            dataBlockTable  = new int[BLOCK_TABLE_LENGTH][]; // array of null int[] references
            kernelTextBlockTable  = new ProgramStatement[TEXT_BLOCK_TABLE_LENGTH][];
            kernelDataBlockTable  = new int[BLOCK_TABLE_LENGTH][];
            stackBlockTable = new int[BLOCK_TABLE_LENGTH][];
            memoryMapBlockTable = new int[MMIO_TABLE_LENGTH][];
            System.gc(); // call garbage collector on any Table memory just deallocated.
         }

          /**
           * Returns the next available word-aligned heap address.  There is no recycling and
           * no heap management!  There is however nearly 4MB of heap space available in Lars.
           *
           * @param numBytes Number of bytes requested.  Should be multiple of 4, otherwise next higher multiple of 4 allocated.
           * @return address of allocated heap storage.
           * @throws IllegalArgumentException if number of requested bytes is negative or exceeds available heap storage
           */
          public long allocateBytesFromHeap(long numBytes) throws IllegalArgumentException {
            long result = heapAddress;
            if (numBytes < 0) {
               throw new IllegalArgumentException("request ("+numBytes+") is negative heap amount");
            }
            long newHeapAddress = heapAddress + numBytes;
            if (newHeapAddress % 4 != 0) {
               newHeapAddress = newHeapAddress + (4 - newHeapAddress % 4) ; // next higher multiple of 4
            }
            if (newHeapAddress >= dataSegmentLimitAddress) {
               throw new IllegalArgumentException("request ("+numBytes+") exceeds available heap storage");
            }
            heapAddress = newHeapAddress;
            return result;
         }


        /**
         * Set byte order to either LITTLE_ENDIAN or BIG_ENDIAN.  Default is LITTLE_ENDIAN.
          *
          * @param order either LITTLE_ENDIAN or BIG_ENDIAN
          */
          public void setByteOrder(boolean order) {
            byteOrder = order;
         }

        /**
         * Retrieve memory byte order.  Default is LITTLE_ENDIAN (like PCs).
          *
          * @return either LITTLE_ENDIAN or BIG_ENDIAN
          */
          public boolean getByteOrder() {
            return byteOrder;
         }


      /*  *******************************  THE SETTER METHODS  ******************************/


       ///////////////////////////////////////////////////////////////////////////////////////
       /**
       * Starting at the given address, write the given value over the given number of bytes.
       * This one does not check for word boundaries, and copies one byte at a time.
       * If length == 1, takes value from low order byte.  If 2, takes from low order half-word.
       *
       * @param address Starting address of Memory address to be set.
       * @param value Value to be stored starting at that address.
       * @param length Number of bytes to be written.
       * @return old value that was replaced by the set operation
       **/

      // Allocates blocks if necessary.
          public int set(long address, int value, int length) throws AddressErrorException {
            int oldValue = 0;
            if (Globals.debug) System.out.println("memory["+address+"] set to "+value+"("+length+" bytes)");
            long relativeByteAddress;
            if (inDataSegment(address)) {
              // in data segment.  Will write one byte at a time, w/o regard to boundaries.
               relativeByteAddress = address - dataSegmentBaseAddress; // relative to data segment start, in bytes
               oldValue = storeBytesInTable(dataBlockTable, relativeByteAddress, length, value);
            }
            else if (address > stackLimitAddress && address <= stackBaseAddress) {
              // in stack.  Handle similarly to data segment write, except relative byte
              // address calculated "backward" because stack addresses grow down from base.
               relativeByteAddress = stackBaseAddress - address;
               oldValue = storeBytesInTable(stackBlockTable, relativeByteAddress, length, value);
            }
            else if (inTextSegment(address)) {
              // Burch Mod (Jan 2013): replace throw with call to setStatement
              // DPS adaptation 5-Jul-2013: either throw or call, depending on setting

               if (Globals.getSettings().getBooleanSetting(Settings.SELF_MODIFYING_CODE_ENABLED)) {
                  ProgramStatement oldStatement = getStatementNoNotify(address);
                  if (oldStatement != null) {
                     oldValue = oldStatement.getBinaryStatement();
                  }
                  setStatement(address, new ProgramStatement(value, address));
               }
               else {
                  throw new AddressErrorException(
                     "Cannot write directly to text segment!",
                     Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
               }
            }
            else if (address >= memoryMapBaseAddress && address < memoryMapLimitAddress) {
              // memory mapped I/O.
               relativeByteAddress = address - memoryMapBaseAddress;
               oldValue = storeBytesInTable(memoryMapBlockTable, relativeByteAddress, length, value);
            }
            else if (inKernelDataSegment(address)) {
              // in kernel data segment.  Will write one byte at a time, w/o regard to boundaries.
               relativeByteAddress = address - kernelDataBaseAddress; // relative to data segment start, in bytes
               oldValue = storeBytesInTable(kernelDataBlockTable, relativeByteAddress, length, value);
            }
            else if (inKernelTextSegment(address)) {
              // DEVELOPER: PLEASE USE setStatement() TO WRITE TO KERNEL TEXT SEGMENT...
               throw new AddressErrorException(
                  "DEVELOPER: You must use setStatement() to write to kernel text segment!",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            else {
              // falls outside Lars addressing range
               throw new AddressErrorException("address out of range ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            // 记录最近一次写内存的信息
            lastWriteAddress = address;
            lastWriteLength  = length;
            notifyAnyObservers(AccessNotice.WRITE, address, length, value);
            return oldValue;
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given word address, write the given value over 4 bytes (a word).
        *  It must be written as is, without adjusting for byte order (little vs big endian).
        *  Address must be word-aligned.
        *
        * @param address Starting address of Memory address to be set.
        * @param value Value to be stored starting at that address.
        * @return old value that was replaced by the set operation.
        * @throws AddressErrorException If address is not on word boundary.
       **/
          public int setRawWord(long address, int value) throws AddressErrorException {
            long relative;
            int oldValue=0;
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("store address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (inDataSegment(address)) {
              // in data segment
               relative = (address - dataSegmentBaseAddress) >> 2; // convert byte address to words
               oldValue = storeWordInTable(dataBlockTable, relative, value);
            }
            else if (address > stackLimitAddress && address <= stackBaseAddress) {
              // in stack.  Handle similarly to data segment write, except relative
              // address calculated "backward" because stack addresses grow down from base.
               relative = (stackBaseAddress - address) >> 2; // convert byte address to words
               oldValue = storeWordInTable(stackBlockTable, relative, value);
            }
            else if (inTextSegment(address)) {
              // Burch Mod (Jan 2013): replace throw with call to setStatement
              // DPS adaptation 5-Jul-2013: either throw or call, depending on setting
               if (Globals.getSettings().getBooleanSetting(Settings.SELF_MODIFYING_CODE_ENABLED)) {
                  ProgramStatement oldStatement = getStatementNoNotify(address);
                  if (oldStatement != null) {
                     oldValue = oldStatement.getBinaryStatement();
                  }
                  setStatement(address, new ProgramStatement(value, address));
               }
               else {
                  throw new AddressErrorException(
                     "Cannot write directly to text segment!",
                     Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
               }
            }
            else if (address >= memoryMapBaseAddress && address < memoryMapLimitAddress) {
              // memory mapped I/O.
               relative = (address - memoryMapBaseAddress) >> 2; // convert byte address to word
               oldValue = storeWordInTable(memoryMapBlockTable, relative, value);
            }
            else if (inKernelDataSegment(address)) {
              // in data segment
               relative = (address - kernelDataBaseAddress) >> 2; // convert byte address to words
               oldValue = storeWordInTable(kernelDataBlockTable, relative, value);
            }
            else if (inKernelTextSegment(address)) {
              // DEVELOPER: PLEASE USE setStatement() TO WRITE TO KERNEL TEXT SEGMENT...
               throw new AddressErrorException(
                      "DEVELOPER: You must use setStatement() to write to kernel text segment!",
                      Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            else {
              // falls outside Lars addressing range
               throw new AddressErrorException("store address out of range ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY,	address);
            }
            notifyAnyObservers(AccessNotice.WRITE, address, WORD_LENGTH_BYTES, value);
            if (Globals.getSettings().getBackSteppingEnabled()) {
               Globals.program.getBackStepper().addMemoryRestoreRawWord(address,oldValue);
            }
            return oldValue;
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given word address, write the given value over 4 bytes (a word).
        *  The address must be word-aligned.
        *
        * @param address Starting address of Memory address to be set.
        * @param value Value to be stored starting at that address.
        * @return old value that was replaced by setWord operation.
        * @throws AddressErrorException If address is not on word boundary.
       **/
          public int setWord(long address, int value,int length) throws AddressErrorException {
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException(
                  "store address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY,address);
            }
            return (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addMemoryRestoreWord(address,set(address, value, length))
               : set(address, value, length);
         }

       public int setWord(long address, int value) throws AddressErrorException {
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException(
                  "store address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY,address);
            }
            return (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addMemoryRestoreWord(address,set(address, value, WORD_LENGTH_BYTES))
               : set(address, value, WORD_LENGTH_BYTES);
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given halfword address, write the lower 16 bits of given value
        *  into 2 bytes (a halfword).
        *
        * @param address Starting address of Memory address to be set.
        * @param value Value to be stored starting at that address.  Only low order 16 bits used.
        * @return old value that was replaced by setHalf operation.
        * @throws AddressErrorException If address is not on halfword boundary.
       **/
          public int setHalf(long address, int value) throws AddressErrorException {
            if (address % 2 != 0) {
               throw new AddressErrorException("store address not aligned on halfword boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            return (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addMemoryRestoreHalf(address,set(address,value,2))
               : set(address, value, 2);
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Writes low order 8 bits of given value into specified Memory byte.
        *
        * @param address Address of Memory byte to be set.
        * @param value Value to be stored at that address.  Only low order 8 bits used.
        * @return old value that was replaced by setByte operation.
        **/

          public int setByte(long address, int value) throws AddressErrorException {
            return (Globals.getSettings().getBackSteppingEnabled())
               ? Globals.program.getBackStepper().addMemoryRestoreByte(address,set(address,value,1))
               : set(address, value, 1);
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Writes 64 bit double value starting at specified Memory address.  Note that
        *  high-order 32 bits are stored in higher (second) memory word regardless
        *  of "endianness".
        *
        * @param address Starting address of Memory address to be set.
        * @param value Value to be stored at that address.
        * @return old value that was replaced by setDouble operation.
        **/
          public double setDouble(long address, double value) throws AddressErrorException {
            int oldHighOrder, oldLowOrder;
            long longValue = Double.doubleToLongBits(value);
            oldHighOrder = set(address+4, Binary.highOrderLongToInt(longValue),4);
            oldLowOrder  = set(address, Binary.lowOrderLongToInt(longValue),4);
            return Double.longBitsToDouble(Binary.twoIntsToLong(oldHighOrder, oldLowOrder));
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Writes 64 bit long value starting at specified Memory address.
        *  High-order 32 bits are stored in higher (second) memory word regardless
        *  of "endianness".
        *
        * @param address Starting address of Memory address to be set.
        * @param value Value to be stored at that address.
        * @return old value that was replaced by setD operation.
        **/
       public long setD(long address, long value,int length) throws AddressErrorException {
           int oldHighOrder, oldLowOrder;
           oldHighOrder = set(address+4, Binary.highOrderLongToInt(value), 4);
           oldLowOrder  = set(address, Binary.lowOrderLongToInt(value), 4);
           return Binary.twoIntsToLong(oldHighOrder, oldLowOrder);
       }

       public long setD(long address, long value) throws AddressErrorException {
           int oldHighOrder, oldLowOrder;
           oldHighOrder = set(address+4, Binary.highOrderLongToInt(value), 4);
           oldLowOrder  = set(address, Binary.lowOrderLongToInt(value), 4);
           return Binary.twoIntsToLong(oldHighOrder, oldLowOrder);
       }


       ////////////////////////////////////////////////////////////////////////////////
      /**
       * Stores ProgramStatement in Text Segment.
       * @param address Starting address of Memory address to be set.  Must be word boundary.
       * @param statement Machine code to be stored starting at that address -- for simulation
       * purposes, actually stores reference to ProgramStatement instead of 32-bit machine code.
       * @throws AddressErrorException If address is not on word boundary or is outside Text Segment.
       * @see ProgramStatement
       **/

          public void setStatement(long address, ProgramStatement statement) throws AddressErrorException {
            if (address % 4 != 0 || !(inTextSegment(address) || inKernelTextSegment(address))) {
               throw new AddressErrorException(
                  "store address to text segment out of range or not aligned to word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (Globals.debug) System.out.println("memory["+address+"] set to "+statement.getBinaryStatement());
            if (inTextSegment(address)) {
               storeProgramStatement(address, statement, textBaseAddress, textBlockTable);
            }
            else {
               storeProgramStatement(address, statement, kernelTextBaseAddress, kernelTextBlockTable);
            }
         }



      /********************************  THE GETTER METHODS  ******************************/

      //////////////////////////////////////////////////////////////////////////////////////////
      /**
       * Starting at the given word address, read the given number of bytes (max 4).
       * This one does not check for word boundaries, and copies one byte at a time.
       * If length == 1, puts value in low order byte.  If 2, puts into low order half-word.
       * @param address Starting address of Memory address to be read.
       * @param length Number of bytes to be read.
       * @return  Value stored starting at that address.
       **/

          public int get(long address, int length) throws AddressErrorException {
            return get(address, length, true);
         }

          // Does the real work, but includes option to NOT notify observers.
          private int get(long address, int length, boolean notify) throws AddressErrorException {
            int value = 0;
            long relativeByteAddress;
            if (inDataSegment(address)) {
              // in data segment.  Will read one byte at a time, w/o regard to boundaries.
               relativeByteAddress = address - dataSegmentBaseAddress; // relative to data segment start, in bytes
               value = fetchBytesFromTable(dataBlockTable, relativeByteAddress, length);
            }
            else if (address > stackLimitAddress && address <= stackBaseAddress) {
              // in stack. Similar to data, except relative address computed "backward"
               relativeByteAddress = stackBaseAddress - address;
               value = fetchBytesFromTable(stackBlockTable, relativeByteAddress, length);
            }

            else if (address >= memoryMapBaseAddress && address < memoryMapLimitAddress) {
              // memory mapped I/O.
               relativeByteAddress = address - memoryMapBaseAddress;
               value = fetchBytesFromTable(memoryMapBlockTable, relativeByteAddress, length);
               if (relativeByteAddress == 0x14 && length == 1) {
                   int rowValue = fetchBytesFromTable(memoryMapBlockTable, 0x12, 1);
                   value = DigitalLabSim.getHexKeyValueForRow(rowValue);
               }
            }
            else if (inTextSegment(address)) {
              // Burch Mod (Jan 2013): replace throw with calls to getStatementNoNotify & getBinaryStatement
              // DPS adaptation 5-Jul-2013: either throw or call, depending on setting
               if (Globals.getSettings().getBooleanSetting(Settings.SELF_MODIFYING_CODE_ENABLED)) {
                  ProgramStatement stmt = getStatementNoNotify(address);
                  value = stmt == null ? 0 : stmt.getBinaryStatement();
               }
               else {
                  throw new AddressErrorException(
                     "Cannot read directly from text segment!",
                     Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
               }
            }
            else if (inKernelDataSegment(address)) {
              // in kernel data segment.  Will read one byte at a time, w/o regard to boundaries.
               relativeByteAddress = address - kernelDataBaseAddress; // relative to data segment start, in bytes
               value = fetchBytesFromTable(kernelDataBlockTable, relativeByteAddress, length);
            }
            else if (inKernelTextSegment(address)) {
              // DEVELOPER: PLEASE USE getStatement() TO READ FROM KERNEL TEXT SEGMENT...
               throw new AddressErrorException(
                  "DEVELOPER: You must use getStatement() to read from kernel text segment!",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            else {
              // falls outside Lars addressing range
               throw new AddressErrorException("address out of range ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (notify) notifyAnyObservers(AccessNotice.READ, address, length, value);
            return value;
         }


      /////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given word address, read a 4 byte word as an int.
        *  It transfers the 32 bit value "raw" as stored in memory, and does not adjust
        *  for byte order (big or little endian).  Address must be word-aligned.
        *
        * @param address Starting address of word to be read.
        * @return  Word (4-byte value) stored starting at that address.
        * @throws AddressErrorException If address is not on word boundary.
       **/

       // Note: the logic here is repeated in getRawWordOrNull() below.  Logic is
       // simplified by having this method just call getRawWordOrNull() then
       // return either the int of its return value, or 0 if it returns null.
       // Doing so would be detrimental to simulation runtime performance, so
       // I decided to keep the duplicate logic.
          public int getRawWord(long address) throws AddressErrorException {
            int value = 0;
            long relative;
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("address for fetch not aligned on word boundary",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (inDataSegment(address)) {
              // in data segment
               relative = (address - dataSegmentBaseAddress) >> 2; // convert byte address to words
               value = fetchWordFromTable(dataBlockTable, relative);
            }
            else if (address > stackLimitAddress && address <= stackBaseAddress) {
              // in stack. Similar to data, except relative address computed "backward"
               relative = (stackBaseAddress - address) >> 2; // convert byte address to words
               value = fetchWordFromTable(stackBlockTable, relative);
            }
            else if (address >= memoryMapBaseAddress && address < memoryMapLimitAddress) {
              // memory mapped I/O.
               relative = (address - memoryMapBaseAddress) >> 2;
               value = fetchWordFromTable(memoryMapBlockTable, relative);
            }
            else if (inTextSegment(address)) {
              // Burch Mod (Jan 2013): replace throw with calls to getStatementNoNotify & getBinaryStatement
              // DPS adaptation 5-Jul-2013: either throw or call, depending on setting
               if (Globals.getSettings().getBooleanSetting(Settings.SELF_MODIFYING_CODE_ENABLED)) {
                  ProgramStatement stmt = getStatementNoNotify(address);
                  value = stmt == null ? 0 : stmt.getBinaryStatement();
               }
               else {
                  throw new AddressErrorException(
                     "Cannot read directly from text segment!",
                     Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
               }
            }
            else if (inKernelDataSegment(address)) {
              // in kernel data segment
               relative = (address - kernelDataBaseAddress) >> 2; // convert byte address to words
               value = fetchWordFromTable(kernelDataBlockTable, relative);
            }
            else if (inKernelTextSegment(address)) {
              // DEVELOPER: PLEASE USE getStatement() TO READ FROM KERNEL TEXT SEGMENT...
               throw new AddressErrorException(
                       "DEVELOPER: You must use getStatement() to read from kernel text segment!",
                        Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            else {
              // falls outside Lars addressing range
               throw new AddressErrorException("address out of range ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            notifyAnyObservers(AccessNotice.READ, address, Memory.WORD_LENGTH_BYTES,value);
            return value;
         }

         /////////////////////////////////////////////////////////////////////////
          /**
           *  Starting at the given word address, read a 4 byte word as an int and return Integer.
           *  It transfers the 32 bit value "raw" as stored in memory, and does not adjust
           *  for byte order (big or little endian).  Address must be word-aligned.
            *
            *  Returns null if reading from text segment and there is no instruction at the
            *  requested address. Returns null if reading from data segment and this is the
            *  first reference to the LARS 4K memory allocation block (i.e., an array to
            *  hold the memory has not been allocated).
            *
            *  This method was developed by Greg Giberling of UC Berkeley to support the memory
            *  dump feature that he implemented in Fall 2007.
           *
           * @param address Starting address of word to be read.
           * @return  Word (4-byte value) stored starting at that address as an Integer.  Conditions
            * that cause return value null are described above.
           * @throws AddressErrorException If address is not on word boundary.
          **/

           // See note above, with getRawWord(), concerning duplicated logic.

          public Integer getRawWordOrNull(long address) throws AddressErrorException {
            Integer value = null;
            long relative;
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("address for fetch not aligned on word boundary",
                     Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (inDataSegment(address)) {
                 // in data segment
               relative = (address - dataSegmentBaseAddress) >> 2; // convert byte address to words
               value = fetchWordOrNullFromTable(dataBlockTable, relative);
            }
            else if (address > stackLimitAddress && address <= stackBaseAddress) {
                 // in stack. Similar to data, except relative address computed "backward"
               relative = (stackBaseAddress - address) >> 2; // convert byte address to words
               value = fetchWordOrNullFromTable(stackBlockTable, relative);
            }
            else if (inTextSegment(address) || inKernelTextSegment(address)) {
               try {
                  value = (getStatementNoNotify(address) == null) ? null : new Integer(getStatementNoNotify(address).getBinaryStatement());
               }
                   catch (AddressErrorException aee) {
                     value = null;               }
            }
            else if (inKernelDataSegment(address)) {
                 // in kernel data segment
               relative = (address - kernelDataBaseAddress) >> 2; // convert byte address to words
               value = fetchWordOrNullFromTable(kernelDataBlockTable, relative);
            }
            else {
                 // falls outside Lars addressing range
               throw new AddressErrorException("address out of range ", Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
               // Do not notify observers.  This read operation is initiated by the
                 // dump feature, not the executing LoongArch program.
            return value;
         }

        /**
         *  Look for first "null" memory value in an address range.  For text segment (binary code), this
          *  represents a word that does not contain an instruction.  Normally use this to find the end of
          *  the program.  For data segment, this represents the first block of simulated memory (block length
          *  currently 4K words) that has not been referenced by an assembled/executing program.
          *
          *  @param baseAddress lowest LoongArch address to be searched; the starting point
          *  @param limitAddress highest LoongArch address to be searched
          *  @return lowest address within specified range that contains "null" value as described above.
          *  @throws AddressErrorException if the base address is not on a word boundary
          */
          public long getAddressOfFirstNull(long baseAddress, long limitAddress) throws AddressErrorException {
            long address = baseAddress;
            for (; address < limitAddress; address += Memory.WORD_LENGTH_BYTES) {
               if (getRawWordOrNull(address) == null) {
                  break;
               }
            }
            return address;
         }


       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given word address, read a 4 byte word as an int.
        *  Does not use "get()"; we can do it faster here knowing we're working only
        *  with full words.
        *
        * @param address Starting address of word to be read.
        * @return  Word (4-byte value) stored starting at that address.
        * @throws AddressErrorException If address is not on word boundary.
       **/
          public int getWord(long address) throws AddressErrorException {
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("fetch address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            return get(address, WORD_LENGTH_BYTES, true);
         }

       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given word address, read a 4 byte word as an int.
        *  Does not use "get()"; we can do it faster here knowing we're working only
        *  with full words.  Observers are NOT notified.
        *
        * @param address Starting address of word to be read.
        * @return  Word (4-byte value) stored starting at that address.
        * @throws AddressErrorException If address is not on word boundary.
       **/
       public int getWordNoNotify(long address) throws AddressErrorException {
            if (address % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("fetch address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            return get(address, WORD_LENGTH_BYTES, false);
         }



       ///////////////////////////////////////////////////////////////////////////////////////
       /**
        *  Starting at the given word address, read a 2 byte word into lower 16 bits of int.
        *
        * @param address Starting address of word to be read.
        * @return  Halfword (2-byte value) stored starting at that address, stored in lower 16 bits.
        * @throws AddressErrorException If address is not on halfword boundary.
       **/
          public int getHalf(long address) throws AddressErrorException {
            if (address % 2 != 0) {
               throw new AddressErrorException("fetch address not aligned on halfword boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            return get(address, 2);
         }


       ///////////////////////////////////////////////////////////////////////////////////////
      /**
       *  Reads specified Memory byte into low order 8 bits of int.
       *
       * @param address Address of Memory byte to be read.
       * @return Value stored at that address.  Only low order 8 bits used.
       **/
      public int getByte(long address) throws AddressErrorException {
            return get(address, 1);
         }

      /**
       *  Reads a 4-byte single-precision floating-point value starting at the given
       *  word-aligned address.
       *
       * @param address Starting address of the float value to be read. Must be word-aligned.
       * @return float value stored at that address.
       * @throws AddressErrorException If address is not on word boundary.
       */
      public float getFloat(long address) throws AddressErrorException {
            int bits = getWord(address);
            return Float.intBitsToFloat(bits);
         }

         public long getD(long address) throws AddressErrorException{
              int LowerByte = get(address,4);
              int HigherByte = get(address+4,4);
              return Binary.twoIntsToLong(HigherByte,LowerByte);
         }

      /**
       * 读取64位双字（8字节）- 64位扩展
       * 地址必须8字节对齐
       * 
       * @param address 起始地址（必须8字节对齐）
       * @return 64位双字值
       * @throws AddressErrorException 如果地址未对齐
       */
      public long getDoubleWord(int address) throws AddressErrorException {
          if (address % 8 != 0) {
              throw new AddressErrorException(
                  "fetch address not aligned on doubleword boundary",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
          }
          
          // 读取两个连续的32位字
          int lowWord = getRawWord(address);
          int highWord = getRawWord(address + 4);
          
          // 组合成64位（小端序）
          return Binary.twoIntsToLong(highWord, lowWord);
      }

      /**
       * 写入64位双字（8字节）- 64位扩展
       * 地址必须8字节对齐
       * 
       * @param address 起始地址（必须8字节对齐）
       * @param value 要写入的64位值
       * @return 被替换的旧值
       * @throws AddressErrorException 如果地址未对齐
       */
      public long setDoubleWord(int address, long value) throws AddressErrorException {
          if (address % 8 != 0) {
              throw new AddressErrorException(
                  "store address not aligned on doubleword boundary",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
          }
          
          // 读取旧值
          long oldValue = getDoubleWord(address);
          
          // 分解为两个32位字
          int lowWord = Binary.lowOrderLongToInt(value);
          int highWord = Binary.highOrderLongToInt(value);
          
          // 写入（小端序）
          setRawWord(address, lowWord);
          setRawWord(address + 4, highWord);
          
          // 记录用于回退
          if (Globals.getSettings().getBackSteppingEnabled()) {
              Globals.program.getBackStepper().addMemoryRestoreDoubleWord(address, oldValue);
          }
          
          return oldValue;
      }

      /**
       * 读取64位双字（不通知观察者）- 64位扩展
       * 
       * @param address 起始地址（必须8字节对齐）
       * @return 64位双字值
       * @throws AddressErrorException 如果地址未对齐
       */
      public long getDoubleWordNoNotify(int address) throws AddressErrorException {
          if (address % 8 != 0) {
              throw new AddressErrorException(
                  "fetch address not aligned on doubleword boundary",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
          }
          
          int lowWord = getWordNoNotify(address);
          int highWord = getWordNoNotify(address + 4);
          
          return Binary.twoIntsToLong(highWord, lowWord);
      }

      ////////////////////////////////////////////////////////////////////////////////
      /**
       * Gets ProgramStatement from Text Segment.
       * @param address Starting address of Memory address to be read.  Must be word boundary.
       * @return reference to ProgramStatement object associated with that address, or null if none.
       * @throws AddressErrorException If address is not on word boundary or is outside Text Segment.
       * @see ProgramStatement
       **/

          public ProgramStatement getStatement(long address) throws AddressErrorException {
            return getStatement(address, true);
             /*
            if (address % 4 != 0 || !(inTextSegment(address) || inKernelTextSegment(address))) {
               throw new AddressErrorException(
                  "fetch address for text segment out of range or not aligned to word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (inTextSegment(address)) {
               return readProgramStatement(address, textBaseAddress, textBlockTable, true);
            }
            else {
               return readProgramStatement(address, kernelTextBaseAddress, kernelTextBlockTable,true);
            }
             */
         }

      ////////////////////////////////////////////////////////////////////////////////
      /**
       * Gets ProgramStatement from Text Segment without notifying observers.
       * @param address Starting address of Memory address to be read.  Must be word boundary.
       * @return reference to ProgramStatement object associated with that address, or null if none.
       * @throws AddressErrorException If address is not on word boundary or is outside Text Segment.
       * @see ProgramStatement
       **/

          public ProgramStatement getStatementNoNotify(long address) throws AddressErrorException {
            return getStatement(address, false);
             /*
            if (address % 4 != 0 || !(inTextSegment(address) || inKernelTextSegment(address))) {
               throw new AddressErrorException(
                  "fetch address for text segment out of range or not aligned to word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (inTextSegment(address)) {
               return readProgramStatement(address, textBaseAddress, textBlockTable, false);
            }
            else {
               return readProgramStatement(address, kernelTextBaseAddress, kernelTextBlockTable, false);
            }
             */
         }

      //////////

          private ProgramStatement getStatement(long address, boolean notify) throws AddressErrorException {
            if (!wordAligned(address)) {
               throw new AddressErrorException(
                  "fetch address for text segment not aligned to word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (!Globals.getSettings().getBooleanSetting(Settings.SELF_MODIFYING_CODE_ENABLED)
             && !(inTextSegment(address) || inKernelTextSegment(address))) {
               throw new AddressErrorException(
                  "fetch address for text segment out of range ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, address);
            }
            if (inTextSegment(address))
               return readProgramStatement(address, textBaseAddress, textBlockTable, notify);
            else if (inKernelTextSegment(address))
               return readProgramStatement(address, kernelTextBaseAddress, kernelTextBlockTable, notify);
            else
               return new ProgramStatement(get(address, WORD_LENGTH_BYTES), address);
         }


      /*********************************  THE UTILITIES  *************************************/

      /**
       *  Utility to determine if given address is word-aligned.
       *  @param address the address to check
       *  @return true if address is word-aligned, false otherwise
       */
          public static boolean wordAligned(long address) {
            return (address % WORD_LENGTH_BYTES == 0);
         }

      /**
       *  Utility to determine if given address is doubleword-aligned.
       *  @param address the address to check
       *  @return true if address is doubleword-aligned, false otherwise
       */
          public static boolean doublewordAligned(long address) {
            return (address % (WORD_LENGTH_BYTES+WORD_LENGTH_BYTES) == 0);
         }

      /**
       * Utility method to align given address to next full word boundary, if not already
       * aligned.
       * @param address  a memory address (any int value is potentially valid)
       * @return address aligned to next word boundary (divisible by 4)
       */
          public static long alignToWordBoundary(long address) {
            if (!wordAligned(address)) {
               if (address > 0)
                  address += (4-(address % WORD_LENGTH_BYTES));
               else
                  address -= (4-(address % WORD_LENGTH_BYTES));
            }
            return address;
         }

      /**
       * Handy little utility to find out if given address is in LARS text
       * segment (starts at Memory.textBaseAddress).
       * Note that LARS does not implement the entire LoongArch text segment space,
       * but it does implement enough for hundreds of thousands of lines
       * of code.
       * @param address integer memory address
       * @return true if that address is within LARS-defined text segment,
       *  false otherwise.
       */
          public static boolean inTextSegment(long address) {
            return  address >= textBaseAddress && address < textLimitAddress;
         }

      /**
       * Handy little utility to find out if given address is in LARS kernel
       * text segment (starts at Memory.kernelTextBaseAddress).
       * @param address integer memory address
       * @return true if that address is within LARS-defined kernel text segment,
       *  false otherwise.
       */
          public static boolean inKernelTextSegment(long address) {
            return  address >= kernelTextBaseAddress && address < kernelTextLimitAddress;
         }

       /**
       * Handy little utility to find out if given address is in LARS data
       * segment (starts at Memory.dataSegmentBaseAddress).
       * Note that LARS does not implement the entire LoongArch data segment space,
       * but it does support at least 4MB.
       * @param address integer memory address
       * @return true if that address is within LARS-defined data segment,
       *  false otherwise.
       */
          public static boolean inDataSegment(long address) {
            return  address >= dataSegmentBaseAddress && address < dataSegmentLimitAddress;
         }

       /**
       * Handy little utility to find out if given address is in LARS kernel data
       * segment (starts at Memory.kernelDataSegmentBaseAddress).
       * @param address integer memory address
       * @return true if that address is within LARS-defined kernel data segment,
       *  false otherwise.
       */
          public static boolean inKernelDataSegment(long address) {
            return  address >= kernelDataBaseAddress && address < kernelDataSegmentLimitAddress;
         }


        /**
       * Handy little utility to find out if given address is in the Memory Map area
       * starts at Memory.memoryMapBaseAddress, range 0xffff0000 to 0xffffffff.
       * @param address integer memory address
       * @return true if that address is within LARS-defined memory map (MMIO) area,
       *  false otherwise.
       */
          public static boolean inMemoryMapSegment(long address) {
            return  address >= memoryMapBaseAddress && address < kernelHighAddress;
         }





      ///////////////////////////////////////////////////////////////////////////
      //  ALL THE OBSERVABLE STUFF GOES HERE.  FOR COMPATIBILITY, Memory IS STILL
      //  EXTENDING OBSERVABLE, BUT WILL NOT USE INHERITED METHODS.  WILL INSTEAD
      //  USE A COLLECTION OF MemoryObserver OBJECTS, EACH OF WHICH IS COMBINATION
      //  OF AN OBSERVER WITH AN ADDRESS RANGE.

      /**
       *  Method to accept registration from observer for any memory address.  Overrides
       *  inherited method.  Note to observers: this class delegates Observable operations
       *  so notices will come from the delegate, not the memory object.
       *  @param obs  the observer
       */

          public void addObserver(Observer obs) {
            try {  // split so start address always >= end address
               this.addObserver(obs, 0, 0x7ffffffc);
               this.addObserver(obs,0x80000000,0xfffffffc);
            }
                catch (AddressErrorException aee) {
                  System.out.println("Internal Error in Memory.addObserver: "+aee);
               }
         }

      /**
       *  Method to accept registration from observer for specific address.  This includes
       *  the memory word starting at the given address. Note to observers: this class delegates Observable operations
       *  so notices will come from the delegate, not the memory object.
       *
       *  @param obs  the observer
       *  @param addr the memory address which must be on word boundary
       */

          public void addObserver(Observer obs, long addr) throws AddressErrorException {
            this.addObserver(obs, addr, addr);
         }


      /**
       *  Method to accept registration from observer for specific address range.  The
       *  last byte included in the address range is the last byte of the word specified
       *  by the ending address. Note to observers: this class delegates Observable operations
       *  so notices will come from the delegate, not the memory object.
       *
       *  @param obs  the observer
       *  @param startAddr the low end of memory address range, must be on word boundary
       *  @param endAddr the high end of memory address range, must be on word boundary
       */
          public void addObserver(Observer obs, long startAddr, long endAddr) throws AddressErrorException {
            if (startAddr % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, startAddr);
            }
            if (endAddr!=startAddr && endAddr % WORD_LENGTH_BYTES != 0) {
               throw new AddressErrorException("address not aligned on word boundary ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, startAddr);
            }
             // upper half of address space (above 0x7fffffff) has sign bit 1 thus is seen as
             // negative.
            if (startAddr>=0 && endAddr<0) {
               throw new AddressErrorException("range cannot cross 0x8000000; please split it up",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, startAddr);
            }
            if (endAddr<startAddr) {
               throw new AddressErrorException("end address of range < start address of range ",
                  Exceptions.ADDRESS_EXCEPTION_MEMORY, startAddr);
            }
            observables.add(new MemoryObservable(obs, startAddr, endAddr));
         }

         /**
           *  Return number of observers
           */
          public int countObservers() {
            return observables.size();
         }

          /**
           *  Remove specified memory observers
           *  @param obs  Observer to be removed
           */
          public void deleteObserver(Observer obs) {
            Iterator it = observables.iterator();
            while (it.hasNext()) {
               ((MemoryObservable)it.next()).deleteObserver(obs);
            }
         }

          /**
           *  Remove all memory observers
           */
          public void deleteObservers() {
            // just drop the collection
            observables = getNewMemoryObserversCollection();
         }

          /**
           * Overridden to be unavailable.  The notice that an Observer
           * receives does not come from the memory object itself, but
           * instead from a delegate.
           * @throws UnsupportedOperationException
           */
          public void notifyObservers() {
            throw new UnsupportedOperationException();
         }

          /**
           * Overridden to be unavailable.  The notice that an Observer
           * receives does not come from the memory object itself, but
           * instead from a delegate.
           * @throws UnsupportedOperationException
           */
          public void notifyObservers(Object obj) {
            throw new UnsupportedOperationException();
         }


          private Collection getNewMemoryObserversCollection() {
            return new Vector();  // Vectors are thread-safe
         }

          /////////////////////////////////////////////////////////////////////////
          // Private class whose objects will represent an observable-observer pair
           // for a given memory address or range.
          private class MemoryObservable extends Observable implements Comparable {
            private long lowAddress, highAddress;

             public MemoryObservable(Observer obs, long startAddr, long endAddr) {
               lowAddress = startAddr;
               highAddress = endAddr;
               this.addObserver(obs);
            }

             public boolean match(long address) {
               return (address >= lowAddress && address <= highAddress-1+WORD_LENGTH_BYTES);
            }

             public void notifyObserver(MemoryAccessNotice notice) {
               this.setChanged();
               this.notifyObservers(notice);
            }

             // Useful to have for future refactoring, if it actually becomes worthwhile to sort
             // these or put 'em in a tree (rather than sequential search through list).
             public int compareTo(Object obj) {
               if (!(obj instanceof MemoryObservable)) {
                  throw new ClassCastException();
               }
               MemoryObservable mo = (MemoryObservable) obj;
               if (this.lowAddress < mo.lowAddress || this.lowAddress==mo.lowAddress && this.highAddress < mo.highAddress) {
                  return -1;
               }
               if (this.lowAddress > mo.lowAddress || this.lowAddress==mo.lowAddress && this.highAddress > mo.highAddress) {
                  return -1;
               }
               return 0;  // they have to be equal at this point.
            }
         }


      /*********************************  THE HELPERS  *************************************/


      ////////////////////////////////////////////////////////////////////////////////
      //
      // Method to notify any observers of memory operation that has just occurred.
      //
      // The "|| Globals.getGui()==null" is a hack added 19 July 2012 DPS.  IF LoongArch simulation
      // is from command mode, Globals.program is null but still want ability to observe.
      // Modified for web mode: always notify if there are observers (web API uses memory observers too).
          private void notifyAnyObservers(int type, long address, int length, int value) {
            lars.GuiHighlightMirror.onMemoryAccess(type, address, length);
            if (this.observables.size() > 0) {
               Iterator it = this.observables.iterator();
               MemoryObservable mo;
               while (it.hasNext()) {
                  mo = (MemoryObservable)it.next();
                  if (mo.match(address)) {
                     mo.notifyObserver(new MemoryAccessNotice(type, address, length, value));
                  }
               }
            }
         }

      ////////////////////////////////////////////////////////////////////////////////
      //
      // Helper method to store 1, 2 or 4 byte value in table that represents LoongArch
      // memory. Originally used just for data segment, but now also used for stack.
      // Both use different tables but same storage method and same table size
      // and block size.
      // Modified 29 Dec 2005 to return old value of replaced bytes.
      //
         private static final boolean STORE = true;
         private static final boolean FETCH = false;

          private int storeBytesInTable(int [][] blockTable,
                                      long relativeByteAddress, int length, int value) {
            return storeOrFetchBytesInTable(blockTable, relativeByteAddress, length, value, STORE);
         }

      ////////////////////////////////////////////////////////////////////////////////
      //
      // Helper method to fetch 1, 2 or 4 byte value from table that represents LoongArch
      // memory.  Originally used just for data segment, but now also used for stack.
      // Both use different tables but same storage method and same table size
      // and block size.
      //

          private int fetchBytesFromTable(int[][] blockTable, long relativeByteAddress, int length) {
            return storeOrFetchBytesInTable(blockTable, relativeByteAddress, length, 0, FETCH);
         }

      ////////////////////////////////////////////////////////////////////////////////
      //
      // The helper's helper.  Works for either storing or fetching, little or big endian.
      // When storing/fetching bytes, most of the work is calculating the correct array element(s)
      // and element byte(s).  This method performs either store or fetch, as directed by its
      // client using STORE or FETCH in last arg.
      // Modified 29 Dec 2005 to return old value of replaced bytes, for STORE.
      //
          private synchronized int storeOrFetchBytesInTable(int [][] blockTable,
                                      long relativeByteAddress, int length, int value, boolean op) {
            long relativeWordAddress;
            int block, offset, bytePositionInMemory, bytePositionInValue;
            int oldValue = 0; // for STORE, return old values of replaced bytes
            int loopStopper = 3-length;
             // IF added DPS 22-Dec-2008. NOTE: has NOT been tested with Big-Endian.
             // Fix provided by Saul Spatz; comments that follow are his.
             // If address in stack segment is 4k + m, with 0 < m < 4, then the
            // relativeByteAddress we want is stackBaseAddress - 4k + m, but the
            // address actually passed in is stackBaseAddress - (4k + m), so we
            // need to add 2m.  Because of the change in sign, we get the
            // expression 4-delta below in place of m.
            if (blockTable == stackBlockTable) {
               long delta = relativeByteAddress % 4;
               if (delta != 0) {
                  relativeByteAddress += ( 4 - delta ) << 1;
               }
            }
            for (bytePositionInValue = 3; bytePositionInValue > loopStopper; bytePositionInValue--) {
               bytePositionInMemory = (int) relativeByteAddress % 4;
               relativeWordAddress = relativeByteAddress >> 2;
               block =(int) relativeWordAddress / BLOCK_LENGTH_WORDS;  // Block number
               offset =(int) relativeWordAddress % BLOCK_LENGTH_WORDS; // Word within that block
               if (blockTable[block] == null) {
                  if (op==STORE)
                     blockTable[block] = new int[BLOCK_LENGTH_WORDS];
                  else
                     return 0;
               }
               if (byteOrder == LITTLE_ENDIAN) bytePositionInMemory = 3 - bytePositionInMemory;
               if (op == STORE) {
                  oldValue = replaceByte(blockTable[block][offset], bytePositionInMemory,
                                                     oldValue, bytePositionInValue);
                  blockTable[block][offset] = replaceByte(value, bytePositionInValue,
                                            blockTable[block][offset], bytePositionInMemory);
               }
               else {// op == FETCH
                  value = replaceByte(blockTable[block][offset], bytePositionInMemory,
                                                             value, bytePositionInValue);
               }
               relativeByteAddress++;
            }
            return (op == STORE)	? oldValue : value;
         }

      ////////////////////////////////////////////////////////////////////////////////
      //
      // Helper method to store 4 byte value in table that represents LoongArch memory.
      // Originally used just for data segment, but now also used for stack.
      // Both use different tables but same storage method and same table size
      // and block size.  Assumes address is word aligned, no endian processing.
      // Modified 29 Dec 2005 to return overwritten value.

          private synchronized int storeWordInTable(int[][] blockTable, long relative, int value) {
            int  block, offset, oldValue;
            block =(int) relative / BLOCK_LENGTH_WORDS;
            offset =(int) relative % BLOCK_LENGTH_WORDS;
            if (blockTable[block] == null) {
                  // First time writing to this block, so allocate the space.
               blockTable[block] = new int[BLOCK_LENGTH_WORDS];
            }
            oldValue = blockTable[block][offset];
            blockTable[block][offset] = value;
            return oldValue;
         }

      ////////////////////////////////////////////////////////////////////////////////
      //
      // Helper method to fetch 4 byte value from table that represents LoongArch memory.
      // Originally used just for data segment, but now also used for stack.
      // Both use different tables but same storage method and same table size
      // and block size.  Assumes word alignment, no endian processing.
      //

          private synchronized int fetchWordFromTable(int[][] blockTable, long relative) {
            int value = 0;
            int block, offset;
            block =(int) relative / BLOCK_LENGTH_WORDS;
            offset =(int) relative % BLOCK_LENGTH_WORDS;
            if (blockTable[block] == null) {
                      // first reference to an address in this block.  Assume initialized to 0.
               value = 0;
            }
            else {
               value = blockTable[block][offset];
            }
            return value;
         }

          ////////////////////////////////////////////////////////////////////////////////
          //
          // Helper method to fetch 4 byte value from table that represents LoongArch memory.
          // Originally used just for data segment, but now also used for stack.
          // Both use different tables but same storage method and same table size
          // and block size.  Assumes word alignment, no endian processing.
           //
           // This differs from "fetchWordFromTable()" in that it returns an Integer and
           // returns null instead of 0 if the 4K table has not been allocated.  Developed
           // by Greg Gibeling of UC Berkeley, fall 2007.
          //

          private synchronized Integer fetchWordOrNullFromTable(int[][] blockTable, long relative) {
            int value = 0;
            int block, offset;
            block =(int) relative / BLOCK_LENGTH_WORDS;
            offset =(int) relative % BLOCK_LENGTH_WORDS;
            if (blockTable[block] == null) {
                          // first reference to an address in this block.  Assume initialized to 0.
               return null;
            }
            else {
               value = blockTable[block][offset];
            }
            return new Integer(value);
         }

      ////////////////////////////////////////////////////////////////////////////////////
      // Returns result of substituting specified byte of source value into specified byte
      // of destination value. Byte positions are 0-1-2-3, listed from most to least
      // significant.  No endian issues.  This is a private helper method used by get() & set().
          private int replaceByte(int sourceValue, int bytePosInSource, int destValue, int bytePosInDest) {
            return
               // Set source byte value into destination byte position; set other 24 bits to 0's...
                ((sourceValue >> (24 - (bytePosInSource << 3)) & 0xFF)
                                                << (24 - (bytePosInDest << 3)))
               // and bitwise-OR it with...
                 |
               // Set 8 bits in destination byte position to 0's, other 24 bits are unchanged.
                (destValue & ~(0xFF << (24 - (bytePosInDest << 3))));
         }

      ///////////////////////////////////////////////////////////////////////
      // Reverses byte sequence of given value.  Can use to convert between big and
      // little endian if needed.
          private int reverseBytes(int source) {
            return  (source >> 24 & 0x000000FF) |
                    (source >> 8  & 0x0000FF00) |
                     (source << 8  & 0x00FF0000) |
                     (source << 24);
         }

      ///////////////////////////////////////////////////////////////////////
      // Store a program statement at the given address.  Address has already been verified
      // as valid.  It may be either in user or kernel text segment, as specified by arguments.
          private void storeProgramStatement(long address, ProgramStatement statement,
                                             long baseAddress, ProgramStatement[][] blockTable) {
            long relative = (address - baseAddress) >> 2; // convert byte address to words
            int block =(int) relative / BLOCK_LENGTH_WORDS;
            int offset =(int) relative % BLOCK_LENGTH_WORDS;
            if (block < TEXT_BLOCK_TABLE_LENGTH) {
               if (blockTable[block] == null) {
                  // No instructions are stored in this block, so allocate the block.
                  blockTable[block] = new ProgramStatement[BLOCK_LENGTH_WORDS];
               }
               blockTable[block][offset] = statement;
            }
         }


      ///////////////////////////////////////////////////////////////////////
      // Read a program statement from the given address.  Address has already been verified
      // as valid.  It may be either in user or kernel text segment, as specified by arguments.
      // Returns associated ProgramStatement or null if none.
      // Last parameter controls whether or not observers will be notified.
          private ProgramStatement readProgramStatement(long address, long baseAddress, ProgramStatement[][] blockTable, boolean notify) {
            long relative = (address - baseAddress) >> 2; // convert byte address to words
            int block =(int) relative / TEXT_BLOCK_LENGTH_WORDS;
            int offset =(int) relative % TEXT_BLOCK_LENGTH_WORDS;
            if (block < TEXT_BLOCK_TABLE_LENGTH) {
               if (blockTable[block] == null || blockTable[block][offset] == null) {
                  // No instructions are stored in this block or offset.
                  if (notify) notifyAnyObservers(AccessNotice.READ, address, Instruction.INSTRUCTION_LENGTH,0);
                  return null;
               }
               else {
                  if (notify) notifyAnyObservers(AccessNotice.READ, address, Instruction.INSTRUCTION_LENGTH, blockTable[block][offset].getBinaryStatement());
                  return blockTable[block][offset];
               }
            }
            if (notify) notifyAnyObservers(AccessNotice.READ, address, Instruction.INSTRUCTION_LENGTH,0);
            return null;
         }

      }
