package lars.loongarch.hardware;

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
 * Models the memory configuration for the simulated LoongArch machine.
 * "configuration" refers to the starting memory addresses for
 * the various memory segments.
 * The default configuration is based on SPIM.  Starting with LARS 3.7,
 * the configuration can be changed.  
 *
 * @author Pete Sanderson 
 * @version August 2009
 */


public class MemoryConfiguration {
    // Identifier is used for saving setting; name is used for display
    private String configurationIdentifier, configurationName;
    private String[] configurationItemNames;
    private long[] configurationItemValues;


    public MemoryConfiguration(String ident, String name, String[] items, long[] values) {
        this.configurationIdentifier = ident;
        this.configurationName = name;
        this.configurationItemNames = items;
        this.configurationItemValues = values;
    }

    public String getConfigurationIdentifier() {
        return configurationIdentifier;
    }

    public String getConfigurationName() {
        return configurationName;
    }

    public long[] getConfigurationItemValues() {
        return configurationItemValues;
    }

    public String[] getConfigurationItemNames() {
        return configurationItemNames;
    }

    public long getTextBaseAddress() {
        return configurationItemValues[0];
    }

    public long getDataSegmentBaseAddress() {
        return configurationItemValues[1];
    }

    public long getExternBaseAddress() {
        return configurationItemValues[2];
    }

    //  public int getGlobalPointer() {
    //    return configurationItemValues[3];
    // }

    public long getDataBaseAddress() {
        return configurationItemValues[3];
    }

    public long getHeapBaseAddress() {
        return configurationItemValues[4];
    }

    public long getStackPointer() {
        return configurationItemValues[5];
    }

    public long getStackBaseAddress() {
        return configurationItemValues[6];
    }

    public long getUserHighAddress() {
        return configurationItemValues[7];
    }

    public long getKernelBaseAddress() {
        return configurationItemValues[8];
    }

    public long getKernelTextBaseAddress() {
        return configurationItemValues[9];
    }

    public long getExceptionHandlerAddress() {
        return configurationItemValues[10];
    }

    public long getKernelDataBaseAddress() {
        return configurationItemValues[11];
    }

    public long getMemoryMapBaseAddress() {
        return configurationItemValues[12];
    }

    public long getKernelHighAddress () {
        return configurationItemValues[13];
    }

    public long getDataSegmentLimitAddress() {
        return configurationItemValues[14];
    }

    public long getTextLimitAddress() {
        return configurationItemValues[15];
    }

    public long getKernelDataSegmentLimitAddress() {
        return configurationItemValues[16];
    }

    public long getKernelTextLimitAddress() {
        return configurationItemValues[17];
    }

    public long getStackLimitAddress() {
        return configurationItemValues[18];
    }

    public long getMemoryMapLimitAddress() {
        return configurationItemValues[19];
    }

}