package com.zb.kl.vvl.resouces;

import cn.hutool.core.io.FileUtil;
import com.zb.kl.kldtmetadata.metadata.FieldDefinition;
import com.zb.kl.kldtmetadata.metadata.ResourceDefinition;
import org.junit.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.TypeDescription;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.List;

/**
 * 资源工具类
 * <p>
 * 可以给函数库类每个方法生成函数注解
 *
 * @author qianyue
 * @since 2024-04-26
 */
public class ResourceTest {

    public static ResourceCollections resourceCollections = null;

    public static void main(String[] args) {

        String strDateUtilsLibrary = "D:\\sources2\\kl-dt-commons\\src\\test\\java\\com\\zb\\kl\\vvl\\resouces\\bak\\DateUtilsLibraryBAK.java";
        String strEncryptionUtilsLibrary = "D:\\sources2\\kl-dt-commons\\src\\test\\java\\com\\zb\\kl\\vvl\\resouces\\bak\\EncryptionUtilsLibraryBAK.java";
        String strGeneralUtilsLibrary = "D:\\sources2\\kl-dt-commons\\src\\test\\java\\com\\zb\\kl\\vvl\\resouces\\bak\\GeneralUtilsLibraryBAK.java";
        ResourceTest resourceTest = new ResourceTest();
        resourceTest.getResource();
//        resourceTest.operate(strDateUtilsLibrary);
        resourceTest.operate(strEncryptionUtilsLibrary);
        resourceTest.operate(strGeneralUtilsLibrary);
    }

    public Constructor getBuiltInEntityCollectionContructor() {
        Constructor constructor = new Constructor(ResourceCollections.class, new LoaderOptions());
        TypeDescription entityCollectionDescription = new TypeDescription(ResourceCollections.class);
        entityCollectionDescription.putListPropertyType("functionLibs", FunctionLibraryDocument.class);
        entityCollectionDescription.putListPropertyType("resources", ResourceDefinition.class);
        constructor.addTypeDescription(entityCollectionDescription);
        return constructor;
    }

    @Test
    public void getResource() {
        Yaml yaml = new Yaml(getBuiltInEntityCollectionContructor());
        InputStream yamlStream = null;
        try {
            yamlStream = ResourceTest.class.getClassLoader().getResourceAsStream("built_in_entity.yaml");
            yamlStream = new FileInputStream("D:\\sources2\\kl-dt-models\\src\\main\\resources\\built_in_entity.yaml");
            resourceCollections = yaml.load(yamlStream);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } finally {
            if (null != yamlStream) {
                try {
                    yamlStream.close();
                } catch (Exception e) {
                    System.out.println("加载内置方法加载流失败");
                }
            }
        }
    }

    public FunctionDocument getFunctionDocument(String libraryName, String functionName) {
        FunctionLibraryDocument functionLibraryDocument = getFunctionLibraryDocument(libraryName);
        for (FunctionDocument document : functionLibraryDocument.getFunctions()) {
            if (functionName.equalsIgnoreCase(document.getName())) {
                return document;
            }
        }
        return null;
    }

    public FunctionLibraryDocument getFunctionLibraryDocument(String libraryName) {
        for (FunctionLibraryDocument document : resourceCollections.getFunctionLibs()) {
            if (libraryName.equalsIgnoreCase(document.getName())) {
                return document;
            }
        }
        return null;
    }

    public void operate(String sourcePath) {
        File sourceFile = new File(sourcePath);
        String sourceFileName = sourceFile.getName().replace(".java", "");
        File targetFile = new File(sourceFile.getParent() + "\\" + sourceFile.getName().replace("BAK.java", ".java"));
        String targetFileName = targetFile.getName().replace(".java", "");
        System.out.println("source path: " + sourceFile.getPath());
        System.out.println("target path: " + targetFile.getPath());
        List<String> lines = FileUtil.readUtf8Lines(sourcePath);
        String classPrefix = "public final class ";
        String methodPrefix = "public static Object ";
        String libraryName = sourceFileName.substring(0, sourceFileName.indexOf("Library"));
        FileUtil.del(targetFile);
        String lineSeparator = System.lineSeparator();
        for (String line : lines) {
            if (line.contains(sourceFileName)) {
                line = line.replace(sourceFileName, targetFileName);
            }
            if (line.contains(classPrefix)) {
                FunctionLibraryDocument functionLibraryDocument = getFunctionLibraryDocument(libraryName);
                String content = "@KLScriptFunctionLibrary(name = \"" + libraryName + "\", description = \"" + functionLibraryDocument.getDescription() + "\")";
                FileUtil.appendUtf8String(content + lineSeparator, targetFile);
            }
            if (line.contains(methodPrefix)) {
                String functionName = line.substring(line.indexOf(methodPrefix) + methodPrefix.length(), line.indexOf("("));
                FunctionDocument functionDocument = getFunctionDocument(libraryName, functionName);
                if (functionDocument != null) {
                    FileUtil.appendUtf8String("    @KLScriptFunction(" + lineSeparator, targetFile);
                    FileUtil.appendUtf8String("            description = \"" + functionDocument.getDescription() + "\"," + lineSeparator, targetFile);
                    if (functionDocument.getParameters() != null) {
                        if (functionDocument.getParameters().size() == 0) {
                            FileUtil.appendUtf8String("            parameters = {}" + lineSeparator, targetFile);
                        } else {
                            FileUtil.appendUtf8String("            parameters = {" + lineSeparator, targetFile);
                            for (int i = 0; i < functionDocument.getParameters().size(); i++) {
                                FieldDefinition parameter = functionDocument.getParameters().get(i);
                                FileUtil.appendUtf8String("                    @KLScriptFunctionParameter(" + lineSeparator, targetFile);
                                FileUtil.appendUtf8String("                            name = \"" + parameter.getName() + "\"," + lineSeparator, targetFile);
                                FileUtil.appendUtf8String("                            description = \"" + parameter.getDescription() + "\"," + lineSeparator, targetFile);
                                FileUtil.appendUtf8String("                            dataType = DataType." + parameter.getDataType() + lineSeparator, targetFile);
                                if (i == functionDocument.getParameters().size() - 1) {
                                    FileUtil.appendUtf8String("                    )" + lineSeparator, targetFile);
                                } else {
                                    FileUtil.appendUtf8String("                    )," + lineSeparator, targetFile);
                                }
                            }
                            FileUtil.appendUtf8String("            }," + lineSeparator, targetFile);
                        }
                    }
                    FieldDefinition result = functionDocument.getResult();
                    if (result != null) {
                        FileUtil.appendUtf8String("            result = @KLScriptFunctionResult(" + lineSeparator, targetFile);
                        FileUtil.appendUtf8String("                    description = \"" + result.getDescription() + "\"," + lineSeparator, targetFile);
                        FileUtil.appendUtf8String("                    dataType = DataType." + result.getDataType() + lineSeparator, targetFile);
                        FileUtil.appendUtf8String("            )" + lineSeparator, targetFile);
                    }
                    FileUtil.appendUtf8String("    )" + lineSeparator, targetFile);
                }
            }
            FileUtil.appendUtf8String(line + lineSeparator, targetFile);
        }
    }
}
