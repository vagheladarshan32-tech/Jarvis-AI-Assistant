package com.darshan.assistant;
public class CommandTest {
 private static void eq(String actual,String expected){if(!expected.equals(actual))throw new AssertionError(actual+" != "+expected);}
 public static void main(String[] args){
 eq(Commands.kind("Hey Jarvis YouTube ખોલ"),"open");
 eq(Commands.kind("અમિતને મેસેજ કર"),"message");
 eq(Commands.kind("રમેશને ફોન કર"),"call");
 eq(Commands.kind("होम स्क्रीन पर जाओ"),"home");
 eq(Commands.kind("પાછળ જા"),"back");
 eq(Commands.kind("મોબાઇલ લોક કર"),"lock");
 eq(Commands.kind("scroll down"),"scrollDown");
 eq(Commands.kind("અવાજ વધાર"),"upVolume");
 eq(Commands.phone("WhatsApp +91 00000 00000: test"),"+910000000000");
 eq(Commands.phone("ફોન ૧૨૩૪૫૬૭૮૯૦"),"1234567890");
 eq(Commands.wake("Hey Jarvis open YouTube"),"open youtube");
 System.out.println("11 command parser tests passed");
 }
}
