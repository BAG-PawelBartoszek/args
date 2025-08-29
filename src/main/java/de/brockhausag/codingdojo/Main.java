package de.brockhausag.codingdojo;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        var arguments = Args.fromSchema();
        arguments.parse(args);

        System.out.println(arguments);
    }
}