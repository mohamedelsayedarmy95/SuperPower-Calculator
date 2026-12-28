"""CMS envelope profile regressions for CAP11-F01, with in-memory fixture keys only.

Each mutation keeps the payload, the certificate and the signature value of a
valid envelope and changes only how the envelope around them is encoded.
"""
import base64
import json
import unittest
from pathlib import Path

import sys
sys.path.insert(0, str(Path(__file__).resolve().parent))

import production_qualification as production
import qualification_guard as guard
from test_director_signing import sign
from test_production_qualification import order_fixture

ROOT = Path(__file__).resolve().parents[3]
SHA1 = bytes.fromhex("06052b0e03021a0500")
SHA256_WITH_RSA = bytes.fromhex("06092a864886f70d01010b0500")


class Node:
    """One definite-length DER element, editable and re-encodable."""

    def __init__(self, tag, content=b"", children=None):
        self.tag, self.content, self.children = tag, content, children
        self.length_octets, self.indefinite = 0, False

    @classmethod
    def parse(cls, data, at=0):
        tag, first, head = data[at], data[at + 1], 2
        length = first
        if first & 0x80:
            head += first & 0x7F
            length = int.from_bytes(data[at + 2:at + head], "big")
        end = at + head + length
        if not tag & 0x20:
            return cls(tag, data[at + head:end]), end
        children, position = [], at + head
        while position < end:
            child, position = cls.parse(data, position)
            children.append(child)
        return cls(tag, children=children), end

    def encode(self):
        body = self.content if self.children is None else b"".join(c.encode() for c in self.children)
        if self.indefinite:
            return bytes((self.tag, 0x80)) + body + b"\x00\x00"
        size = len(body)
        if not self.length_octets and size < 0x80:
            return bytes((self.tag, size)) + body
        octets = self.length_octets or (size.bit_length() + 7) // 8
        return bytes((self.tag, 0x80 | octets)) + size.to_bytes(octets, "big") + body


def signed_data(tree):
    return tree.children[1].children[0]


def nonminimal_outer_length(tree):
    tree.length_octets = 3


def nonminimal_inner_length(tree):
    signed_data(tree).length_octets = 3


def indefinite_explicit_content(tree):
    tree.children[1].indefinite = True


def indefinite_signed_data(tree):
    signed_data(tree).indefinite = True


def empty_crl_field(tree):
    signed_data(tree).children.insert(4, Node(0xA1, children=[]))


def populated_crl_field(tree):
    revocation = Node(0x30, children=[Node(0x02, b"\x00")])
    signed_data(tree).children.insert(4, Node(0xA1, children=[revocation]))


def attached_empty_content(tree):
    signed_data(tree).children[2].children.append(Node(0xA0, children=[Node(0x04)]))


def extra_digest_algorithm(tree):
    signed_data(tree).children[1].children.insert(0, Node(0x30, SHA1))


def digest_parameters_omitted(tree):
    del signed_data(tree).children[1].children[0].children[1]


def other_signature_identifier(tree):
    signer = signed_data(tree).children[-1].children[0]
    node, _ = Node.parse(bytes((0x30, len(SHA256_WITH_RSA))) + SHA256_WITH_RSA)
    signer.children[3] = node


class DirectorEnvelopeProfileTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.raw = guard.encoded(order_fixture())
        result = sign(cls.raw)
        if result.returncode:
            raise AssertionError(result.stderr.decode(errors="replace"))
        produced = json.loads(result.stdout)
        cls.envelope = base64.b64decode(produced["Signature"])
        cls.pin = guard.sha(base64.b64decode(produced["DER"]))

    def verify(self, envelope):
        production.verify_cms(self.raw, envelope, self.pin, ROOT / production.VERIFIER)

    def test_reviewed_signer_envelope_round_trips_and_verifies(self):
        tree, end = Node.parse(self.envelope)
        self.assertEqual(len(self.envelope), end)
        self.assertEqual(self.envelope, tree.encode())
        self.verify(self.envelope)

    def test_every_other_encoding_of_the_envelope_is_rejected(self):
        for mutate in (nonminimal_outer_length, nonminimal_inner_length, indefinite_explicit_content,
                       indefinite_signed_data, empty_crl_field, populated_crl_field, attached_empty_content,
                       extra_digest_algorithm, digest_parameters_omitted, other_signature_identifier):
            tree, _ = Node.parse(self.envelope)
            mutate(tree)
            envelope = tree.encode()
            with self.subTest(mutate.__name__):
                self.assertNotEqual(self.envelope, envelope)
                with self.assertRaisesRegex(ValueError, "verification failed"):
                    self.verify(envelope)


if __name__ == "__main__":
    unittest.main()
