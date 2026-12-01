import datetime as dt
import unittest

import bingo


class FindCalls(unittest.TestCase):
    def test_letter_and_digits(self):
        self.assertEqual(bingo.find_calls("Your Bingo Bells numbers: B 7, N-42 and O 68."),
                         [("B", 7), ("N", 42), ("O", 68)])

    def test_glued_and_words(self):
        self.assertEqual(bingo.find_calls("first up G52, then under the I, twenty-three"),
                         [("G", 52), ("I", 23)])

    def test_as_in(self):
        self.assertEqual(bingo.find_calls("that's B as in boy, fourteen"), [("B", 14)])

    def test_number_must_fit_column(self):
        self.assertEqual(bingo.find_calls("I 5 minutes ago, B 40, O 3"), [])

    def test_repeats_collapse(self):
        self.assertEqual(bingo.find_calls("G 52. Again, that's G 52."), [("G", 52)])

    def test_ordinary_speech(self):
        self.assertEqual(bingo.find_calls("It's 12 degrees at 7:40 and the high is 20."), [])


class Card(unittest.TestCase):
    card = [[1, 16, 31, 46, 61],
            [2, 17, 32, 47, 62],
            [3, 18, 0, 48, 63],
            [4, 19, 34, 49, 64],
            [5, 20, 35, 50, 65]]

    def test_row(self):
        self.assertEqual(bingo.winning_lines(self.card, [3, 18, 48, 63]), [[3, 18, 0, 48, 63]])

    def test_diagonal(self):
        self.assertTrue(bingo.winning_lines(self.card, [1, 17, 49, 65]))

    def test_no_bingo(self):
        self.assertEqual(bingo.winning_lines(self.card, [1, 2, 3, 4]), [])
        self.assertEqual(bingo.closest(self.card, [1, 2, 3, 4]), (1, [5]))


class Posted(unittest.TestCase):
    def test_contest_page(self):
        page = ("<p><strong>Bingo Numbers Announced:</strong></p>\n"
                "<p>11/30/26 &#8211; I18, B8, N43, N45, N39, B12, I22, N40, and B1</p>\n"
                "<p>12/1/26 – G52, O70</p><h3>Contest Rules:</h3>")
        self.assertEqual(bingo.parse_posted(page), {
            dt.date(2026, 11, 30): [18, 8, 43, 45, 39, 12, 22, 40, 1],
            dt.date(2026, 12, 1): [52, 70],
        })


class Weeks(unittest.TestCase):
    def test_weeks(self):
        self.assertEqual(bingo.week_of(dt.date(2026, 11, 30)), 1)
        self.assertEqual(bingo.week_of(dt.date(2026, 12, 4)), 1)
        self.assertEqual(bingo.week_of(dt.date(2026, 12, 7)), 2)
        self.assertEqual(bingo.week_of(dt.date(2026, 12, 23)), 4)
        self.assertIsNone(bingo.week_of(dt.date(2026, 12, 24)))


if __name__ == "__main__":
    unittest.main()
