
JAVAC:=javac
FLAGS:=-Xlint:unchecked -Xlint:deprecation

SRC_DIR := ./

JAVA_FILES := $(shell find $(SRC_DIR) -name "*.java")

CLASS_FILES := $(patsubst %.java,%.class,$(JAVA_FILES))

# class_files:
	# echo $(CLASS_FILES)
	
Lars.jar: all
	jar cmf mainclass.txt Lars.jar PseudoOps.txt Config.properties Syscall.properties Settings.properties mainclass.txt MipsXRayOpcode.xml registerDatapath.xml controlDatapath.xml ALUcontrolDatapath.xml  Lars.java Lars.class images lars


all: $(CLASS_FILES)

%.class: $(SRC_DIR)/%.java
	$(JAVAC) $(FLAGS) $<



run: 
	java -jar Lars.jar

clear : clear.sh
	./clear.sh