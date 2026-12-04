import struct
import unittest

from tools.inspect_pe import PEFormatError, inspect_pe


def make_pe32_with_import() -> bytes:
    data = bytearray(0x400)
    data[:2] = b"MZ"
    struct.pack_into("<I", data, 0x3C, 0x80)
    data[0x80:0x84] = b"PE\0\0"
    # COFF: x86, one section, 224-byte PE32 optional header.
    struct.pack_into("<HHIIIHH", data, 0x84, 0x014C, 1, 0, 0, 0, 224, 0x0102)
    opt = 0x98
    struct.pack_into("<H", data, opt, 0x10B)
    struct.pack_into("<H", data, opt + 68, 3)  # Windows console
    struct.pack_into("<I", data, opt + 92, 16)  # NumberOfRvaAndSizes
    struct.pack_into("<II", data, opt + 96 + 8, 0x1000, 40)  # import directory
    sec = opt + 224
    data[sec:sec + 8] = b".rdata\0\0"
    struct.pack_into("<IIII", data, sec + 8, 0x100, 0x1000, 0x200, 0x200)
    # IMAGE_IMPORT_DESCRIPTOR: name RVA at section RVA + 0x40.
    struct.pack_into("<IIIII", data, 0x200, 0, 0, 0, 0x1040, 0)
    struct.pack_into("<IIIII", data, 0x214, 0, 0, 0, 0, 0)
    data[0x240:0x24C] = b"KERNEL32.dll\0"
    return bytes(data)


class InspectPETests(unittest.TestCase):
    def test_reads_x86_pe_and_imports(self):
        result = inspect_pe(make_pe32_with_import())
        self.assertEqual(result["machine"], "x86")
        self.assertEqual(result["optional_header_bits"], 32)
        self.assertEqual(result["subsystem"], "Windows console")
        self.assertEqual(result["imports"], ["KERNEL32.dll"])

    def test_rejects_non_pe_file(self):
        with self.assertRaises(PEFormatError):
            inspect_pe(b"not a windows executable")

    def test_rejects_truncated_pe_signature(self):
        data = bytearray(make_pe32_with_import())
        data[0x80:0x84] = b"NOPE"
        with self.assertRaises(PEFormatError):
            inspect_pe(bytes(data))


if __name__ == "__main__":
    unittest.main()
