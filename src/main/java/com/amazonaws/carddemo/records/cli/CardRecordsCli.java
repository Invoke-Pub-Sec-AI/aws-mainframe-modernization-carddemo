package com.amazonaws.carddemo.records.cli;

import com.amazonaws.carddemo.records.layout.CardLayout;
import com.amazonaws.carddemo.records.layout.XrefLayout;
import com.amazonaws.carddemo.records.model.CardRecord;
import com.amazonaws.carddemo.records.model.XrefRecord;
import com.amazonaws.carddemo.records.reader.FixedRecordReader;
import com.amazonaws.carddemo.records.reader.PartialRecordException;
import com.amazonaws.carddemo.records.validation.AsciiProfileValidator;
import com.amazonaws.carddemo.records.validation.DigitValidator;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CardRecordsCli {
    private CardRecordsCli() { }
    public static void main(String[] args) { System.exit(run(args, System.out, System.err)); }
    public static int run(String[] args, OutputStream stdout, PrintStream stderr) {
        if (args.length < 4 || args.length > 5 || !"--profile".equals(args[2]) || !"ascii".equals(args[3]) || (args.length == 5 && !"--validate".equals(args[4]))) {
            stderr.println("usage: card-records <card|xref> <path> --profile ascii [--validate]"); return 2;
        }
        if (!"card".equals(args[0]) && !"xref".equals(args[0])) {
            stderr.println("unsupported record type; expected card or xref"); return 2;
        }
        boolean validate = args.length == 5;
        try (InputStream input = Files.newInputStream(Path.of(args[1]))) {
            long records;
            int copies;
            if ("card".equals(args[0])) { records = processCard(input, stdout, validate); copies = 1; }
            else { records = processXref(input, stdout, validate); copies = 2; }
            stderr.println("records=" + records + " outputImages=" + (records * copies));
            return 0;
        } catch (ValidationFailure | IllegalArgumentException | PartialRecordException e) {
            stderr.println("record rejected: " + e.getMessage()); return 3;
        } catch (OutputFailure e) {
            stderr.println("I/O failure: unable to write output"); return 4;
        } catch (IOException e) {
            stderr.println("I/O failure: " + e.getMessage()); return 4;
        }
    }
    private static long processCard(InputStream in, OutputStream out, boolean validate) throws IOException {
        return FixedRecordReader.read(in, CardLayout.LENGTH, bytes -> {
            CardRecord record = CardRecord.parse(bytes);
            requireProfile(AsciiProfileValidator.validate(record));
            requireValid(validate, DigitValidator.validate(record));
            write(out, record.serialize(), 1);
        });
    }
    private static long processXref(InputStream in, OutputStream out, boolean validate) throws IOException {
        return FixedRecordReader.read(in, XrefLayout.LENGTH, bytes -> {
            XrefRecord record = XrefRecord.parse(bytes);
            requireProfile(AsciiProfileValidator.validate(record));
            requireValid(validate, DigitValidator.validate(record));
            write(out, record.serialize(), 2);
        });
    }
    private static void requireValid(boolean enabled, List<?> violations) { if (enabled && !violations.isEmpty()) throw new ValidationFailure(violations.size() + " digit-field violation(s)"); }
    private static void requireProfile(List<?> violations) { if (!violations.isEmpty()) throw new ValidationFailure(violations.size() + " non-ASCII field violation(s)"); }
    private static void write(OutputStream out, byte[] bytes, int copies) {
        try { for (int i = 0; i < copies; i++) { out.write(bytes); out.write('\n'); } }
        catch (IOException e) { throw new OutputFailure(e); }
    }
    private static final class ValidationFailure extends RuntimeException { ValidationFailure(String message) { super(message); } }
    private static final class OutputFailure extends RuntimeException { OutputFailure(IOException cause) { super("output write failed", cause); } }
}
