
JAVAC:=javac
FLAGS:=-Xlint:unchecked -Xlint:deprecation

SRC_DIR := ./

JAVA_FILES := $(shell find $(SRC_DIR) -name "*.java")

CLASS_FILES := $(patsubst %.java,%.class,$(JAVA_FILES))

.PHONY: all run clean clear

# class_files:
	# echo $(CLASS_FILES)
	
Lars.jar: all
	jar cmf mainclass.txt Lars.jar PseudoOps.txt Config.properties Syscall.properties Settings.properties mainclass.txt LoongArchXRayOpcode.xml registerDatapath.xml controlDatapath.xml ALUcontrolDatapath.xml  Lars.java Lars.class images lars


all: $(CLASS_FILES)

%.class: $(SRC_DIR)/%.java
	$(JAVAC) $(FLAGS) $<



run: 
	java -jar Lars.jar

clean:
	find $(SRC_DIR) -type f \( -name "*.class" -o -name "*~" -o -name ".DS_Store" \) -delete
	@remaining=$$(find $(SRC_DIR) -type f -name "*.class" | wc -l); \
	echo "Remaining .class files: $$remaining"; \
	test "$$remaining" -eq 0
