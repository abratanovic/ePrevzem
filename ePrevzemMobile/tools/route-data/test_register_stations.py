import unittest

from register_stations import load_locations, split_address


class SplitAddressTest(unittest.TestCase):
    def test_house_number_is_the_last_number_with_an_optional_letter(self):
        self.assertEqual(split_address("Krtina 144"), ("Krtina", "144"))
        self.assertEqual(split_address("Trg svobode 2 C"), ("Trg svobode", "2 C"))
        self.assertEqual(split_address("Ulica 1. maja 2 A"), ("Ulica 1. maja", "2 A"))
        self.assertEqual(split_address("Kidričeva cesta 2a"), ("Kidričeva cesta", "2a"))

    def test_address_without_a_house_number_is_rejected(self):
        with self.assertRaises(ValueError):
            split_address("Glavni trg")

    def test_every_bundled_address_can_be_split(self):
        locations = load_locations()
        self.assertEqual(len(locations), 126)
        for location in locations:
            self.assertEqual(" ".join(split_address(location["address"])), location["address"])


if __name__ == "__main__":
    unittest.main()
