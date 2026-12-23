import unittest
from runtime_privacy_contract import verify, instructions

MAIN = """  protected void onCreate(android.os.Bundle);
    Code:
       0: getstatic #1 // Field android/os/Build$VERSION.SDK_INT:I
       3: bipush 33
       5: if_icmplt 13
       8: aload_0
       9: iconst_0
      10: invokevirtual #2 // Method setRecentsScreenshotEnabled:(Z)V
      13: aload_0
      14: invokespecial #9 // Method applyScreenPrivacy:(Lcom/goreecloud/androidaccess/ScreenPrivacy;)V
      17: invokestatic #3 // Method androidx/activity/compose/ComponentActivityKt.setContent$default:()V
      20: return
  protected void onResume();
"""
SUPPORT = """  public static final void SupportScreen();
    Code:
""" + "".join(f"""      {i*6}: getstatic #4 // Field ReportKeyboardOptions:Landroidx/compose/foundation/text/KeyboardOptions;
      {i*6+3}: invokestatic #5 // Method androidx/compose/material3/OutlinedTextFieldKt.OutlinedTextField:()V
""" for i in range(4)) + """      24: return
  static {};
    Code:
       0: new #6 // class androidx/compose/foundation/text/KeyboardOptions
       3: dup
       4: iconst_0
       5: iconst_0
       6: invokestatic #7 // Method java/lang/Boolean.valueOf:(Z)Ljava/lang/Boolean;
       9: iconst_0
      10: iconst_0
      11: aconst_null
      12: aconst_null
      13: aconst_null
      14: bipush 125
      16: aconst_null
      17: invokespecial #8 // Method androidx/compose/foundation/text/KeyboardOptions."<init>":(ILjava/lang/Boolean;IILandroidx/compose/ui/text/input/PlatformImeOptions;Ljava/lang/Boolean;Landroidx/compose/ui/text/intl/LocaleList;ILkotlin/jvm/internal/DefaultConstructorMarker;)V
      20: putstatic #4 // Field ReportKeyboardOptions:Landroidx/compose/foundation/text/KeyboardOptions;
      23: return
}
"""

class PrivacyContractTests(unittest.TestCase):
    def test_operandless_instruction_does_not_consume_next_line(self):
        self.assertEqual(instructions("  0: iconst_0\n  1: return\n"),
                         [(0, "iconst_0", ""), (1, "return", "")])

    def test_positive_control(self):
        verify(MAIN, SUPPORT)

    def test_wrong_api_guard(self):
        with self.assertRaisesRegex(ValueError, "API 33"):
            verify(MAIN.replace("bipush 33", "bipush 32"), SUPPORT)

    def test_wrong_recents_boolean(self):
        with self.assertRaisesRegex(ValueError, "non-false"):
            verify(MAIN.replace("iconst_0", "iconst_1"), SUPPORT)

    def test_branch_does_not_skip_call(self):
        with self.assertRaisesRegex(ValueError, "must skip"):
            verify(MAIN.replace("if_icmplt 13", "if_icmplt 10"), SUPPORT)

    def test_recents_request_missing(self):
        with self.assertRaisesRegex(ValueError, "exactly one"):
            verify(MAIN.replace("setRecentsScreenshotEnabled", "other"), SUPPORT)

    def test_screenshot_choice_missing_or_late(self):
        with self.assertRaisesRegex(ValueError, "Screenshot choice"):
            verify(MAIN.replace("applyScreenPrivacy", "other"), SUPPORT)
        with self.assertRaisesRegex(ValueError, "Screenshot choice"):
            verify(MAIN.replace("      17: invokestatic", "      12: invokestatic"), SUPPORT)

    def test_defaulted_keyboard_boolean(self):
        with self.assertRaisesRegex(ValueError, "explicit false"):
            verify(MAIN, SUPPORT.replace("bipush 125", "bipush 127"))

    def test_keyboard_true(self):
        with self.assertRaisesRegex(ValueError, "initialization shape"):
            verify(MAIN, SUPPORT.replace("5: iconst_0", "5: iconst_1"))

    def test_report_field_missing_option(self):
        with self.assertRaisesRegex(ValueError, "four report fields"):
            verify(MAIN, SUPPORT.replace("0: getstatic #4", "0: nop #4", 1))

if __name__ == "__main__":
    unittest.main()
