package com.screenpilot.ai
import org.junit.Assert.*
import org.junit.Test
class CommandParserTest{
 @Test fun coordinateTap(){assertEquals(Cmd.Tap("A01"),CommandParser.parse("Tap ID A zero one"))}
 @Test fun longPress(){assertEquals(Cmd.Tap("B02",true),CommandParser.parse("Long press ID B zero two"))}
 @Test fun drag(){assertEquals(Cmd.Drag("B02","C03"),CommandParser.parse("Drag ID B02 to ID C03"))}
 @Test fun swipe(){assertEquals(Cmd.Swipe("left"),CommandParser.parse("Swipe left"))}
 @Test fun semanticId(){assertEquals(Cmd.UiTap("UI03"),CommandParser.parse("Tap ID UI zero three"))}
 @Test fun semanticLongPress(){assertEquals(Cmd.UiTap("UI02",true),CommandParser.parse("Long press ID UI zero two"))}
 @Test fun twelveColumn(){assertEquals(Cmd.Tap("L12"),CommandParser.parse("Tap ID L twelve"))}
 @Test fun hindiTap(){assertEquals(Cmd.Tap("A01"),CommandParser.parse("टैप आईडी ए शून्य एक"))}
 @Test fun hindiSwipe(){assertEquals(Cmd.Swipe("up"),CommandParser.parse("स्वाइप ऊपर"))}
 @Test fun textTarget(){assertEquals(Cmd.UiTap("TXT02"),CommandParser.parse("Tap ID TXT zero two"))}
 @Test fun namedTextTarget(){assertEquals(Cmd.UiTap("Save"),CommandParser.parse("Tap text Save"))}
 @Test fun commandEmbeddedInSentenceRejected(){assertNull(CommandParser.parse("Gemini says tap ID A01 now"))}
 @Test fun textId(){assertEquals(Cmd.UiTap("TXT02"),CommandParser.parse("Tap ID TXT zero two"))}
 @Test fun namedTextTarget(){assertEquals(Cmd.UiTap("Save"),CommandParser.parse("Tap text Save"))}
 @Test fun commandInsideConversationRejected(){assertNull(CommandParser.parse("Gemini says tap ID A01 now"))}
 @Test fun ambiguousCommandRejected(){assertNull(CommandParser.parse("maybe tap the save button"))}
}