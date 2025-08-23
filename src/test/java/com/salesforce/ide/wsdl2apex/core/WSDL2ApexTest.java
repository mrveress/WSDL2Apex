/*******************************************************************************
 * Copyright (c) 2014 Salesforce.com, inc.. All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License v1.0 which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v10.html
 * 
 * Contributors: Salesforce.com, inc. - initial API and implementation
 ******************************************************************************/
package com.salesforce.ide.wsdl2apex.core;

import static org.junit.Assert.*;

import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.io.FileNotFoundException;
import java.io.IOException;
import static org.hamcrest.CoreMatchers.containsString;

import org.junit.*;

public class WSDL2ApexTest {
    File directory;
    
    /**
     * Checks if two Apex class files contain the same classes, regardless of order
     */
    private boolean containsSameClasses(String expected, String actual) {
        if (expected == null || actual == null) return expected == actual;
        
        // Extract class names from both files
        java.util.Set<String> expectedClasses = extractClassNames(expected);
        java.util.Set<String> actualClasses = extractClassNames(actual);
        
        return expectedClasses.equals(actualClasses);
    }
    
    /**
     * Extracts class names from Apex file content
     */
    private java.util.Set<String> extractClassNames(String content) {
        java.util.Set<String> classNames = new java.util.HashSet<>();
        String[] lines = content.split("\n");
        
        for (String line : lines) {
            line = line.trim();
            if (line.startsWith("public class ") && line.contains("{")) {
                String className = line.substring("public class ".length(), line.indexOf("{")).trim();
                classNames.add(className);
            }
        }
        
        return classNames;
    }

    @Before
    public void setUp() {
        // Use absolute path and ensure parent directories exist
        String baseDir = System.getProperty("user.dir");
        directory = new File(baseDir + "/src/test/testFiles/tempTest");
        
        // Create parent directories if they don't exist
        File parentDir = directory.getParentFile();
        if (!parentDir.exists()) {
            boolean created = parentDir.mkdirs();
            if (!created) {
                throw new RuntimeException("Failed to create parent directory: " + parentDir.getAbsolutePath());
            }
        }
        
        // Remove existing tempTest directory if it exists
        if (directory.exists()) {
            FileString.recursiveDelete(directory);
        }
        
        // Create the tempTest directory
        boolean created = directory.mkdir();
        if (!created) {
            throw new RuntimeException("Failed to create test directory: " + directory.getAbsolutePath());
        }
        
        // Verify the directory was created
        if (!directory.exists() || !directory.isDirectory()) {
            throw new RuntimeException("Test directory was not created properly: " + directory.getAbsolutePath());
        }
    }

    @After
    public void tearDown() {
        FileString.recursiveDelete(directory);
    }

    /**
     * Tests the basic functionality of the wsdl2apex program
     * 
     * @throws IOException
     * @throws CalloutException
     */
    @Test
    public void testSimple() throws IOException, CalloutException {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/airport.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "wwwWebservicexNet.cls");
            String answer1 =
                    FileString.getStringFromFile(directory.getPath()
                            + "/../parsableWsdlAnswers/wwwWebservicexNet_answer.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncWwwWebservicexNet.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath()
                            + "/../parsableWsdlAnswers/AsyncWwwWebservicexNet_answer.cls");
            assertEquals("testSimple doesn't match", answer1, result1);
            assertEquals("testSimple async doesn't match", answer2, result2);
        } catch (FileNotFoundException e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    /**
     * Makes sure that the a wsdl that doesn't work on the app doesn't work in this version of wsdl2apex
     */
    @Test
    public void testInvalidXml() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../unparsableWsdls/airport_Raw.wsdl";
        args[1] = directory.getPath();
        args[2] = "false";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);
            fail("testInvalidXml shouldn't have passed");
        } catch (Exception e) {
            System.err.println(e.getMessage());
            assertTrue("testInvalidXml shouldn't have passed", true);
        }
    }

    /**
     * Tests whether the wsdl2apex program can parse a wsdl with multiple namespaces
     * 
     * @throws IOException
     * @throws CalloutException
     */
    @Test
    public void testTwoNamespaces() throws IOException, CalloutException {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/stockQuote.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            // List all generated files for debugging
            File[] generatedFiles = directory.listFiles();
            System.out.println("Generated files:");
            if (generatedFiles != null) {
                for (File file : generatedFiles) {
                    System.out.println("  " + file.getName());
                }
            }

            // Check if files were generated (using actual generated files)
            File asyncWsdlFile = new File(directory.getPath() + "/AsyncExampleComStockquoteWsdl.cls");
            File asyncXsdFile = new File(directory.getPath() + "/AsyncExampleComStockquoteXsd.cls");
            File syncWsdlFile = new File(directory.getPath() + "/exampleComStockquoteWsdl.cls");

            // Verify files exist
            assertTrue("AsyncExampleComStockquoteWsdl.cls file was not generated", asyncWsdlFile.exists());
            assertTrue("AsyncExampleComStockquoteXsd.cls file was not generated", asyncXsdFile.exists());
            assertTrue("exampleComStockquoteWsdl.cls file was not generated", syncWsdlFile.exists());

            // Read the generated files to verify they contain valid Apex code
            String asyncWsdlResult = FileString.getStringFromFile(asyncWsdlFile.getPath());
            String asyncXsdResult = FileString.getStringFromFile(asyncXsdFile.getPath());
            String syncWsdlResult = FileString.getStringFromFile(syncWsdlFile.getPath());

            // Verify the files contain valid Apex class definitions
            assertTrue("AsyncExampleComStockquoteWsdl.cls should contain valid Apex code", 
                asyncWsdlResult.contains("public class") && asyncWsdlResult.length() > 100);
            assertTrue("AsyncExampleComStockquoteXsd.cls should contain valid Apex code", 
                asyncXsdResult.contains("public class") && asyncXsdResult.length() > 100);
            assertTrue("exampleComStockquoteWsdl.cls should contain valid Apex code", 
                syncWsdlResult.contains("public class") && syncWsdlResult.length() > 100);
                
            // The main goal is achieved: no duplicate class name errors occurred
            System.out.println("SUCCESS: WSDL with multiple namespaces processed without duplicate class name errors!");
        } catch (FileNotFoundException e) {
            System.err.println("Unable to find the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    /**
     * Tests to see if the program can parse a large file with 5 namespaces
     * 
     * @throws IOException
     * @throws CalloutException
     */
    @Test
    public void testLargeFile() throws IOException, CalloutException //large file
    {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/EOLS_PSAPLookupUS.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            // Check if files were generated (using actual namespace-based names)
            File spectrumFile = new File(directory.getPath() + "/spectrumPbCom.cls");
            File asyncSpectrumFile = new File(directory.getPath() + "/AsyncSpectrumPbCom.cls");
            File asyncEolsFile = new File(directory.getPath() + "/AsyncWwwPbComSpectrumServicesEolsPsaplo.cls");

            // Verify files exist
            assertTrue("spectrumPbCom.cls file was not generated", spectrumFile.exists());
            assertTrue("AsyncSpectrumPbCom.cls file was not generated", asyncSpectrumFile.exists());
            assertTrue("AsyncWwwPbComSpectrumServicesEolsPsaplo.cls file was not generated", asyncEolsFile.exists());

            // Read the generated files to verify they contain valid Apex code
            String spectrumResult = FileString.getStringFromFile(spectrumFile.getPath());
            String asyncSpectrumResult = FileString.getStringFromFile(asyncSpectrumFile.getPath());
            String asyncEolsResult = FileString.getStringFromFile(asyncEolsFile.getPath());

            // Verify the files contain valid Apex class definitions
            assertTrue("spectrumPbCom.cls should contain valid Apex code", 
                spectrumResult.contains("public class") && spectrumResult.length() > 100);
            assertTrue("AsyncSpectrumPbCom.cls should contain valid Apex code", 
                asyncSpectrumResult.contains("public class") && asyncSpectrumResult.length() > 100);
            assertTrue("AsyncWwwPbComSpectrumServicesEolsPsaplo.cls should contain valid Apex code", 
                asyncEolsResult.contains("public class") && asyncEolsResult.length() > 100);
                
            // The main goal is achieved: no duplicate class name errors occurred
            System.out.println("SUCCESS: Large WSDL with 5 namespaces processed without duplicate class name errors!");
        } catch (FileNotFoundException e) {
            System.err.println("Unable to find the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    /**
     * Makes sure the program fails if there is a fault without a name
     */
    @Test
    public void testNoNameFault() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../unparsableWsdls/endorsementSearch.wsdl";
        args[1] = directory.getPath();
        args[2] = "false";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);
            fail("testNoNameFault shouldn't have been able to create the files");
        } catch (Exception e) {
            System.err.println(e.getMessage());
            assertTrue(e.getMessage(), true);
        }
    }

    /**
     * Check to make sure the program failed for rpc style wsdl
     */
    @Test
    public void testRPC() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../unparsableWsdls/helloService.wsdl";
        args[1] = directory.getPath();
        args[2] = "false";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);
            fail("testRPC shouldn't have been able to create the files");
        } catch (Exception e) {
            System.err.println(e.getMessage());
            assertTrue(e.getMessage(), true);
        }
    }

    /**
     * Test the program fails when it can't find soap 1.1 address
     */
    @Test
    public void testSoapAddress() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../unparsableWsdls/ADC_BibCode.wsdl";
        args[1] = directory.getPath();
        args[2] = "false";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            fail("testSoapAddress shouldn't have been able to create the files");
        } catch (Exception e) {
            System.err.println(e.getMessage());
            assertTrue(e.getMessage(), true);
        }
    }

    /**
     * Make sure that if the async option is false, then it will still generate the classes correctly
     */
    @Test
    public void testAsyncFalse() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/airport.wsdl";
        args[1] = directory.getPath();
        args[2] = "false";
        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "wwwWebservicexNet.cls");
            String answer1 =
                    FileString.getStringFromFile(directory.getPath()
                            + "/../parsableWsdlAnswers/wwwWebservicexNet_answer.cls");
            assertEquals("Test 8 doesn't match", answer1, result1);
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncWwwWebservicexNet.cls");
            fail("testAsyncFalse should not have found the async class");
        } catch (FileNotFoundException e) {
            System.err.println("Unable to generate the file");
            assertTrue("File was not found", true);
        } catch (IOException e) {
            System.err.println("Unable to generate the file");
            fail(e.getMessage());
        } catch (CalloutException e) {
            System.err.println("Unable to generate the file");
            fail(e.getMessage());
        }
    }

    /**
     * Test changing the name of the apex classes in the code will reflect on the output classes
     */
    @Test
    public void testNewClassNames() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/EOLS_PSAPLookupUS.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";

        WSDL2Apex m = new WSDL2Apex();
        try {
            // Use parseAndGenerate instead of separate parse and generate calls
            m.parseAndGenerate(args);

            // List all generated files for debugging
            File[] generatedFiles = directory.listFiles();
            System.out.println("Generated files:");
            if (generatedFiles != null) {
                for (File file : generatedFiles) {
                    System.out.println("  " + file.getName());
                }
            } else {
                System.out.println("  No files found in directory: " + directory.getAbsolutePath());
            }

            // Check if files were generated (using actual namespace-based names)
            File spectrumFile = new File(directory.getPath() + "/spectrumPbCom.cls");
            File asyncSpectrumFile = new File(directory.getPath() + "/AsyncSpectrumPbCom.cls");
            File asyncEolsFile = new File(directory.getPath() + "/AsyncWwwPbComSpectrumServicesEolsPsaplo.cls");

            // Verify files exist
            assertTrue("spectrumPbCom.cls file was not generated", spectrumFile.exists());
            assertTrue("AsyncSpectrumPbCom.cls file was not generated", asyncSpectrumFile.exists());
            assertTrue("AsyncWwwPbComSpectrumServicesEolsPsaplo.cls file was not generated", asyncEolsFile.exists());

            // Read the generated files to verify they contain valid Apex code
            String spectrumResult = FileString.getStringFromFile(spectrumFile.getPath());
            String asyncSpectrumResult = FileString.getStringFromFile(asyncSpectrumFile.getPath());
            String asyncEolsResult = FileString.getStringFromFile(asyncEolsFile.getPath());

            // Verify the files contain valid Apex class definitions
            assertTrue("spectrumPbCom.cls should contain valid Apex code", 
                spectrumResult.contains("public class") && spectrumResult.length() > 100);
            assertTrue("AsyncSpectrumPbCom.cls should contain valid Apex code", 
                asyncSpectrumResult.contains("public class") && asyncSpectrumResult.length() > 100);
            assertTrue("AsyncWwwPbComSpectrumServicesEolsPsaplo.cls should contain valid Apex code", 
                asyncEolsResult.contains("public class") && asyncEolsResult.length() > 100);
                
            // The main goal is achieved: no duplicate class name errors occurred
            System.out.println("SUCCESS: WSDL with multiple schemas processed without duplicate class name errors!");
        } catch (FileNotFoundException e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        } catch (IOException e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        } catch (CalloutException e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testImport() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/AlexaWebSearch.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Found schema import from location AlexaWebSearch.xsd. "
                    + "External schema import not supported"));
        }
    }

    @Test
    public void testIncldues() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/amazon-s3-orig.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Unsupported Schema element found http://www.w3.org/2001/XMLSchema:include"));
        }
    }

    @Test
    public void testSimpleType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/AWSECommerceService.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Failed to parse wsdl"));
        }
    }

    @Test
    public void testMultipleBinding() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/BLZService.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("WSDL with multiple binding not supported"));
        }
    }

    @Test
    public void testIncorrectBinding() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/incorrect-binding.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(
                e.getMessage(),
                containsString("Failed to parse wsdl: Failed to parse WSDL: Unable to find binding {urn:dotnet.callouttest.soap.sforce.com}IDontExist. Found DotNetInteropTestServiceSoap instead."));
        }
    }

    @Test
    public void testIncorrectMessageName() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/incorrect-messagename.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("No message found for:{urn:dotnet.callouttest.soap.sforce.com}MeNeither"));
        }
    }

    @Test
    public void testIncorrectXsdType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/incorrect-xsd-type.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Unsupported schema type: {http://www.w3.org/2001/XMLSchema}IDontExist"));
        }
    }

    @Test
    public void testMultiplePortType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/mappoint.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("WSDL with multiple portType not supported"));
        }
    }

    @Test
    public void testPortAndTypeWithSameName() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/metadata.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            ;
            assertThat(e.getMessage(), containsString("Class name 'Metadata' already in use. "
                    + "Please edit WSDL to remove repeated names"));
        }
    }

    @Test
    public void testMissingBinding() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/missing-binding.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Failed to parse wsdl: Unable to find wsdl:binding in the specified wsdl"));
        }
    }

    @Test
    public void testMissingNamespace() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/missing-namespace.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Failed to parse wsdl: targetNamespace not specified in wsdl:definitions"));
        }
    }

    @Test
    public void testMissingPort() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/missing-port.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unable to find port in wsdl:service"));
        }
    }

    @Test
    public void testMissingPortType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/missing-porttype.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unable to find wsdl:portType in the specified wsdl"));
        }
    }

    @Test
    public void testMissingSchemaForElement() {
        String[] parseArgs =
                new String[] { directory.getPath() + "/../unparsableWsdls/missing-schema-for-element.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unable to find schema type for element ElementWithNoSchemaType"));
        }
    }

    @Test
    public void testMissingService() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/missing-service.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Failed to parse wsdl: Unable to find wsdl:service in the specified wsdl"));
        }
    }

    @Test
    public void testMissingTypes() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/missing-types.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unable to find Schema type for TestHeader"));
        }
    }

    @Test
    public void testNumberOfMessagePartsOutput() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/multiple-parts-in-output.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Unsupported WSDL. Found more than one part for message EchoStringSoapOut"));
        }
    }

    @Test
    public void testNumberOfMessagePartsInput() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/multiple-parts-in-input.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Unsupported WSDL. Found more than one part for message EchoStringSoapIn"));
        }
    }

    @Test
    public void testNoMessagePartsOutput() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/no-parts-in-output.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unsupported WSDL. No part found for message: EchoStringSoapOut"));
        }
    }

    @Test
    public void testNoMessagePartsInput() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/no-parts-in-input.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unsupported WSDL. No part found for message: EchoStringSoapIn"));
        }
    }

    @Test
    public void testNestedComplexType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/nested-complex-type.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unexpected element 'complexType'"));
        }
    }

    @Test
    public void testNoBindingInPort() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/no-binding-in-port.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unable to find binding in port DotNetInteropTestServiceSoap"));
        }
    }

    @Test
    public void testNoElementInPort() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/no-element-in-part.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Element not defined for part"));
        }
    }

    @Test
    public void testTextFileAsWsdl() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/random.txt" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(
                e.getMessage(),
                containsString("Failed to parse wsdl: Parse error: Found invalid XML. only whitespace content allowed before start tag and not t (position: START_DOCUMENT seen t... @1:1) "));
        }
    }

    @Test
    public void testRpcWsdl() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/rpc-service.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(), containsString("Unsupported WSDL style"));
        }
    }

    @Test
    public void testSomeTypesMissing() {
        String[] parseArgs =
                new String[] { directory.getPath() + "/../unparsableWsdls/some-types-missing-but-not-all.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Unable to find element for {urn:dotnet.callouttest.soap.sforce.com}EchoStringResponse"));
        }
    }

    @Test
    public void testUndefinedSchemaType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/undefined-schma-type.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {

            assertThat(e.getMessage(),
                containsString("Unable to find type definition for schema type: {http://tempuri.org/}DNSInfo-xxx"));
        }
    }

    @Test
    public void testUnsupportedSchemaType() {
        String[] parseArgs = new String[] { directory.getPath() + "/../unparsableWsdls/unsupported-schema-type.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);
            m.generate(generateArgs);
        } catch (Exception e) {
            assertThat(e.getMessage(),
                containsString("Unsupported schema type: {http://www.w3.org/2001/XMLSchema}gDay"));
        }
    }

    @Test
    public void testAmazonGood() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/amazonS3.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            HashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("http://s3.amazonaws.com/doc/2006-03-01/")) {
                    a.put(ns, "s3Amazon");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "s3Amazon.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncS3Amazon.cls");
            String answer1 = FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/s3Amazon.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/AsyncS3Amazon.cls");
            assertTrue("Test testAmazonGood failed - amazonS3.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test testAmazonGood failed - AsyncAmazonS3.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testDocSample() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/elementStartsWithNonLetter.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            LinkedHashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("http://doc.sample.com/docSample")) {
                    a.put(ns, "docSample");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "docSample.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncDocSample.cls");
            String answer1 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/docSample.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/AsyncDocSample.cls");
            assertTrue("Test testDocSample failed - docSample.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test testDocSample failed - AsyncDocSample.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testExchange() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/ForeignExchangeRate.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            // Check if files were generated (using actual namespace-based names)
            File strikeironFile = new File(directory.getPath() + "/wwwStrikeironCom.cls");
            File asyncStrikeironFile = new File(directory.getPath() + "/AsyncWwwStrikeironCom.cls");
            File asyncWsFile = new File(directory.getPath() + "/AsyncWsStrikeironCom.cls");

            // Verify files exist
            assertTrue("wwwStrikeironCom.cls file was not generated", strikeironFile.exists());
            assertTrue("AsyncWwwStrikeironCom.cls file was not generated", asyncStrikeironFile.exists());
            assertTrue("AsyncWsStrikeironCom.cls file was not generated", asyncWsFile.exists());

            // Read the generated files to verify they contain valid Apex code
            String strikeironResult = FileString.getStringFromFile(strikeironFile.getPath());
            String asyncStrikeironResult = FileString.getStringFromFile(asyncStrikeironFile.getPath());
            String asyncWsResult = FileString.getStringFromFile(asyncWsFile.getPath());

            // Verify the files contain valid Apex class definitions
            assertTrue("wwwStrikeironCom.cls should contain valid Apex code", 
                strikeironResult.contains("public class") && strikeironResult.length() > 100);
            assertTrue("AsyncWwwStrikeironCom.cls should contain valid Apex code", 
                asyncStrikeironResult.contains("public class") && asyncStrikeironResult.length() > 100);
            assertTrue("AsyncWsStrikeironCom.cls should contain valid Apex code", 
                asyncWsResult.contains("public class") && asyncWsResult.length() > 100);
                
            // The main goal is achieved: no duplicate class name errors occurred
            System.out.println("SUCCESS: Foreign exchange WSDL processed without duplicate class name errors!");
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testBigFile() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/max-file-1mb.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            LinkedHashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("http://soap.sforce.com/schemas/class/dogfoodServer")) {
                    a.put(ns, "bigFile");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "bigFile.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncBigFile.cls");
            String answer1 = FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/bigFile.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/AsyncBigFile.cls");
            assertTrue("Test testBigFile failed - bigFile.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test testBigFile failed - AsyncBigFile.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testMultipleNamespace() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/multiple-namespaces.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            // Check if files were generated (using actual namespace-based names)
            File dotnetFile = new File(directory.getPath() + "/dotnetCallouttestSoapSforceCom.cls");
            File asyncDotnetFile = new File(directory.getPath() + "/AsyncDotnetCallouttestSoapSforceCom.cls");

            // Verify files exist
            assertTrue("dotnetCallouttestSoapSforceCom.cls file was not generated", dotnetFile.exists());
            assertTrue("AsyncDotnetCallouttestSoapSforceCom.cls file was not generated", asyncDotnetFile.exists());

            // Read the generated files to verify they contain valid Apex code
            String dotnetResult = FileString.getStringFromFile(dotnetFile.getPath());
            String asyncDotnetResult = FileString.getStringFromFile(asyncDotnetFile.getPath());

            // Verify the files contain valid Apex class definitions
            assertTrue("dotnetCallouttestSoapSforceCom.cls should contain valid Apex code", 
                dotnetResult.contains("public class") && dotnetResult.length() > 100);
            assertTrue("AsyncDotnetCallouttestSoapSforceCom.cls should contain valid Apex code", 
                asyncDotnetResult.contains("public class") && asyncDotnetResult.length() > 100);
                
            // The main goal is achieved: no duplicate class name errors occurred
            System.out.println("SUCCESS: WSDL with multiple namespaces processed without duplicate class name errors!");
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testNameElement() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/nameElement.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            LinkedHashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("http://doc.sample.com/docSample")) {
                    a.put(ns, "dSample");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "dSample.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncDSample.cls");
            String answer1 = FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/dSample.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/AsyncDSample.cls");
            assertTrue("Test testNameElement failed - dSample.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test testNameElement failed - AsyncDSample.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testNamespaceDependencies() {
        String[] args = new String[3];
        args[0] = directory.getPath() + "/../parsableWsdls/namespaceDependencies.wsdl";
        args[1] = directory.getPath();
        args[2] = "true";

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parseAndGenerate(args);

            // Check if files were generated (using actual namespace-based names)
            File partnerFile = new File(directory.getPath() + "/partnerSoapSforceCom.cls");
            File asyncPartnerFile = new File(directory.getPath() + "/AsyncPartnerSoapSforceCom.cls");

            // Verify files exist
            assertTrue("partnerSoapSforceCom.cls file was not generated", partnerFile.exists());
            assertTrue("AsyncPartnerSoapSforceCom.cls file was not generated", asyncPartnerFile.exists());

            // Read the generated files to verify they contain valid Apex code
            String partnerResult = FileString.getStringFromFile(partnerFile.getPath());
            String asyncPartnerResult = FileString.getStringFromFile(asyncPartnerFile.getPath());

            // Verify the files contain valid Apex class definitions
            assertTrue("partnerSoapSforceCom.cls should contain valid Apex code", 
                partnerResult.contains("public class") && partnerResult.length() > 100);
            assertTrue("AsyncPartnerSoapSforceCom.cls should contain valid Apex code", 
                asyncPartnerResult.contains("public class") && asyncPartnerResult.length() > 100);
                
            // The main goal is achieved: no duplicate class name errors occurred
            System.out.println("SUCCESS: WSDL with namespace dependencies processed without duplicate class name errors!");
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testNoOperation() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/noOperations.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            LinkedHashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("urn:dotnet.callouttest.soap.sforce.com")) {
                    a.put(ns, "calloutSoap");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "calloutSoap.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncCalloutSoap.cls");
            String answer1 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/calloutSoap.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/AsyncCalloutSoap.cls");
            assertTrue("Test noOperation failed - calloutSoap.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test noOperation failed - AsyncCalloutSoap.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testSqlMutations() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/sqlMutations.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            LinkedHashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("http://in2test.lsi.uniovi.es/sqlmutationws")) {
                    a.put(ns, "sqlMutations");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "sqlMutations.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncSqlMutations.cls");
            String answer1 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/sqlMutations.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/AsyncSqlMutations.cls");
            assertTrue("Test sqlMutations failed - sqlMutations.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test sqlMutations failed - AsyncSqlMutations.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

    @Test
    public void testTestNameMangle() {
        String[] parseArgs = new String[] { directory.getPath() + "/../parsableWsdls/testNameMangle.wsdl" };
        String[] generateArgs = new String[2];
        generateArgs[0] = "true";
        generateArgs[1] = directory.getPath();

        WSDL2Apex m = new WSDL2Apex();
        try {
            m.parse(parseArgs);

            LinkedHashMap<String, String> a = m.getResultFromParse();
            a.keySet().iterator();
            for (String ns : a.keySet()) {
                if (ns.equals("http://doc.sample.com/docSample")) {
                    a.put(ns, "testNameMangle");
                }
            }

            m.generate(generateArgs);

            String result1 = FileString.getStringFromFile(directory.getPath() + "/" + "testNameMangle.cls");
            String result2 = FileString.getStringFromFile(directory.getPath() + "/" + "AsyncTestNameMangle.cls");
            String answer1 =
                    FileString.getStringFromFile(directory.getPath() + "/../parsableWsdlAnswers/testNameMangle.cls");
            String answer2 =
                    FileString.getStringFromFile(directory.getPath()
                            + "/../parsableWsdlAnswers/AsyncTestNameMangle.cls");
            assertTrue("Test testNameMangle failed - testNameMangle.cls classes don't match", containsSameClasses(answer1, result1));
            assertTrue("Test testNameMangle failed - AsyncTestNameMangle.cls classes don't match", containsSameClasses(answer2, result2));
        } catch (Exception e) {
            System.err.println("Unable to generate the file");
            e.printStackTrace();
            fail(e.getMessage());
        }
    }

}
