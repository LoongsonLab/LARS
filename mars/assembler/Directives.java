   package mars.assembler;

   import java.util.ArrayList;

/*
Copyright (c) 2003-2012,  Pete Sanderson and Kenneth Vollmar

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
 * 表示 MIPS 汇编程序指令的类。 如果 Java 具有枚举类型，则这些
 * 可能会以这种方式实现。 每个指令都由一个唯一的对象表示。
 * 指令名称表示它所代表的指令。 例如，DATA
 * 表示 MIPS .data 指令。
 * 
 * @author Pete Sanderson
 * @version August 2003
 **/

    public final class Directives {
   
      private static ArrayList directiveList = new ArrayList();
      public static final Directives DATA   = new Directives(".data", "Subsequent items stored in Data segment at next available address");
      public static final Directives TEXT   = new Directives(".text", "Subsequent items (instructions) stored in Text segment at next available address");
      public static final Directives WORD   = new Directives(".word", "Store the listed value(s) as 32 bit words on word boundary");//若LARS是32位，那此处不做修改
      public static final Directives ASCII  = new Directives(".ascii", "Store the string in the Data segment but do not add null terminator");
      public static final Directives ASCIIZ = new Directives(".asciiz", "Store the string in the Data segment and add null terminator");
      public static final Directives BYTE   = new Directives(".byte", "Store the listed value(s) as 8 bit bytes");
      public static final Directives ALIGN  = new Directives(".align", "Align next data item on specified byte boundary (4对齐到16字节)");//不清楚龙芯如何解决非对称仍然正确运行
      public static final Directives HALF   = new Directives(".half", "Store the listed value(s) as 16 bit halfwords on halfword boundary");
      public static final Directives SPACE  = new Directives(".space", "Reserve the next specified number of bytes in Data segment");
      public static final Directives DOUBLE = new Directives(".double", "Store the listed value(s) as double precision floating point");
      public static final Directives FLOAT  = new Directives(".float", "Store the listed value(s) as single precision floating point");
      public static final Directives EXTERN = new Directives(".extern", "Declare the listed label and byte length to be a global data field");
      //下面两条是mips中的命名约定，龙芯中不一定有，我知道是否需要
      public static final Directives KDATA  = new Directives(".kdata", "Subsequent items stored in Kernel Data segment at next available address");
      public static final Directives KTEXT  = new Directives(".ktext", "Subsequent items (instructions) stored in Kernel Text segment at next available address");
      public static final Directives GLOBL  = new Directives(".globl", "Declare the listed label(s) as global to enable referencing from other files");
      public static final Directives SET    = new Directives(".set", "Set assembler variables.  Currently ignored but included for SPIM compatability");
      /*  EQV added by DPS 11 July 2012 */
      public static final Directives EQU    = new Directives(".equ", "Define a symbolic constant that allows assigning a specific value to a given name in an assembly program.");
      /* MACRO and END_MACRO added by Mohammad Sekhavat Oct 2012 */    
      public static final Directives MACRO  = new Directives(".macro", "Begin macro definition.  See .endm");
      public static final Directives ENDM = new Directives(".endm", "End macro definition.  See .macro");
      /*  INCLUDE added by DPS 11 Jan 2013 */
      public static final Directives INCLUDE   = new Directives(".include", "Insert the contents of the specified file.  Put filename in quotes.");

      //添加的部分,仅进行了定义
      public static final Directives COMMON =new Directives(".common","Universal symbol, similar to uninitialized global variables");
      public static final Directives LOCAL =new Directives(".local","a universal symbol, similar to an uninitialized global variable in C language.");
      public static final Directives TYPE =new Directives(".type","The assembler directive that defines a symbol type is .type, which is often followed by types@function and @object, respectively, indicating that the current symbol is a function and a variable. ");
      public static final Directives SIZE =new Directives(".size","The assembler directive .size name, expression is used to set the size of symbols, where name is the symbol name.");
    private String descriptor;
      private String description; // help text
   
       private Directives() {
      // private ctor assures no objects can be created other than those above.
         this.descriptor  = "generic";
         this.description = "";
         directiveList.add(this);
      }
   
       private Directives(String name, String description) {
         this.descriptor  = name;
         this.description = description;
         directiveList.add(this);
      }
   
   /**
    * Find Directive object, if any, which matches the given String.
    * 
    * @param str A String containing candidate directive name (e.g. ".ascii")
    * @return If match is found, returns matching Directives object, else returns <tt>null</tt>.
    **/
    
       public static Directives matchDirective(String str) {
         Directives match;
         for (int i=0; i<directiveList.size(); i++) {
            match = (Directives) directiveList.get(i);
            if (str.equalsIgnoreCase(match.descriptor)) {
               return match;
            }
         }
         return null;
      }
   
   
   /**
    * Find Directive object, if any, which contains the given string as a prefix. For example,
    * ".a" will match ".ascii", ".asciiz" and ".align"
    * 
    * @param str A String 
    * @return If match is found, returns ArrayList of matching Directives objects, else returns <tt>null</tt>.
    **/
    
       public static ArrayList prefixMatchDirectives(String str) {
         ArrayList matches = null;
         for (int i=0; i<directiveList.size(); i++) {
            if (((Directives) directiveList.get(i)).descriptor.toLowerCase().startsWith(str.toLowerCase())) {
               if (matches == null) {
                  matches = new ArrayList();
               }
               matches.add(directiveList.get(i));
            }
         }
         return matches;
      }
   
   
   /**
   * Produces String-ified version of Directive object
   * 
   * @return String representing Directive: its MIPS name
   **/
   
       public String toString() {
         return this.descriptor;
      }
   
   
   /**
   * Get name of this Directives object
   * 
   * @return name of this MIPS directive as a String
   **/
   
       public String getName() {
         return this.descriptor;
      }
   
   /**
   * Get description of this Directives object
   * 
   * @return description of this MIPS directive (for help purposes)
   **/
   
       public String getDescription() {
         return this.description;
      }
   
   /**
   * Produces List of Directive objects
   * 
   * @return MIPS Directive
   **/
       public static ArrayList getDirectiveList() {
         return directiveList;
      }
   
   
   /**
   * Lets you know whether given directive is for integer (WORD,HALF,BYTE).
   * 
   * @param direct a MIPS directive
   * @return true if given directive is FLOAT or DOUBLE, false otherwise
   **/
       public static boolean isIntegerDirective(Directives direct) {
         return direct == Directives.WORD || direct == Directives.HALF || direct == Directives.BYTE;
      }
   	
   	
   /**
   * Lets you know whether given directive is for floating number (FLOAT,DOUBLE).
   *
   * @param direct a MIPS directive
   * @return true if given directive is FLOAT or DOUBLE, false otherwise.
   **/  		
       public static boolean isFloatingDirective(Directives direct) {
         return direct == Directives.FLOAT || direct == Directives.DOUBLE;
      }
   
   }