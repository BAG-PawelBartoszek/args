package de.brockhausag.codingdojo;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ArgsTest {

    @Test
    void defaultsWennNichtVorhanden() {
        Args a = Args.fromSchema("l:bool,p:int,d:string,g:string[],n:int[]");
        a.parse(new String[]{}); // keine Argumente

        assertFalse(a.getBoolean('l'));
        assertEquals(0, a.getInt('p'));
        assertEquals("", a.getString('d'));
        assertEquals(List.of(), a.getStringList('g'));
        assertEquals(List.of(), a.getIntList('n'));
    }

    @Test
    void basicParsingMitListUndNegativenZahlen() {
        Args a = Args.fromSchema("l:bool,p:int,d:string,g:string[],n:int[]");
        a.parse(new String[]{"-l", "-p", "8080", "-d", "/usr/logs", "-g", "this,is,a,list", "-n", "1,2,-3,5"});

        assertTrue(a.getBoolean('l'));
        assertEquals(8080, a.getInt('p'));
        assertEquals("/usr/logs", a.getString('d'));
        assertEquals(List.of("this", "is", "a", "list"), a.getStringList('g'));
        assertEquals(List.of(1, 2, -3, 5), a.getIntList('n'));
    }

    @Test
    void reihenfolgeIstEgal() {
        Args a = Args.fromSchema("l:bool,p:int,d:string");
        a.parse(new String[]{"-d", "/tmp", "-l", "-p", "1234"});

        assertTrue(a.getBoolean('l'));
        assertEquals(1234, a.getInt('p'));
        assertEquals("/tmp", a.getString('d'));
    }

    @Test
    void fehlenderWertErzeugtKlaresFehlerbild() {
        Args a = Args.fromSchema("p:int");
        ArgsException ex = assertThrows(ArgsException.class, () -> a.parse(new String[]{"-p"}));
        assertEquals(ArgsException.ErrorCode.MISSING_VALUE, ex.getCode());
    }

    @Test
    void booleanFlagDarfKeinenWertHaben() {
        Args a = Args.fromSchema("l:bool");
        ArgsException ex = assertThrows(ArgsException.class, () -> a.parse(new String[]{"-l", "true"}));
        assertEquals(ArgsException.ErrorCode.UNEXPECTED_VALUE, ex.getCode());
    }

    @Test
    void unbekanntesFlag() {
        Args a = Args.fromSchema("l:bool");
        ArgsException ex = assertThrows(ArgsException.class, () -> a.parse(new String[]{"-x"}));
        assertEquals(ArgsException.ErrorCode.UNEXPECTED_ARGUMENT, ex.getCode());
    }

    @Test
    void doppeltesFlag() {
        Args a = Args.fromSchema("p:int");
        ArgsException ex = assertThrows(ArgsException.class, () -> a.parse(new String[]{"-p", "1", "-p", "2"}));
        assertEquals(ArgsException.ErrorCode.DUPLICATE_FLAG, ex.getCode());
    }

    @Test
    void negativerIntegerWirdNichtAlsFlagVerwechselt() {
        Args a = Args.fromSchema("p:int");
        a.parse(new String[]{"-p", "-3"});
        assertEquals(-3, a.getInt('p'));
    }

    @Test
    void integerListeMitNegativenZahlen() {
        Args a = Args.fromSchema("n:int[]");
        a.parse(new String[]{"-n", "-1,0,2,-5"});
        assertEquals(List.of(-1, 0, 2, -5), a.getIntList('n'));
    }

    @Test
    void schemaFehlerWerdenFruehEntdeckt() {
        ArgsException ex = assertThrows(ArgsException.class, () -> Args.fromSchema("pp:int"));
        assertEquals(ArgsException.ErrorCode.MALFORMED_SCHEMA, ex.getCode());
    }
}
