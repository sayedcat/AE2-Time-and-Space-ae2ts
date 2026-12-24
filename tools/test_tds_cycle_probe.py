"""Small independent checks for the experimental exact replay, not game tests."""
import collections
import unittest

from tds_joint_cycle_probe import replay, variants
from tds_scc_cycle_probe import components


class ReplayTests(unittest.TestCase):
    def test_net_gain_requires_seed(self):
        columns=[(0,0,collections.Counter(A=1),collections.Counter(A=2))]
        self.assertFalse(replay(columns,[3],collections.Counter(), 'A',3)['complete'])
        self.assertTrue(replay(columns,[3],collections.Counter(A=1), 'A',3)['complete'])

    def test_shared_seed_alternation(self):
        columns=[(0,0,collections.Counter(A=2),collections.Counter(B=1)),
                 (1,0,collections.Counter(B=1),collections.Counter(A=3))]
        result=replay(columns,[3,3],collections.Counter(A=2),'A',3)
        self.assertTrue(result['complete'])
        self.assertEqual(result['available']['A'],5)

    def test_catalyst_is_not_created_by_net_balance(self):
        columns=[(0,0,collections.Counter(seed=1,raw=1),collections.Counter(seed=1,out=1))]
        self.assertFalse(replay(columns,[1],collections.Counter(raw=1),'out',1)['complete'])
        self.assertTrue(replay(columns,[1],collections.Counter(raw=1,seed=1),'out',1)['complete'])

    def test_integer_batch_cannot_use_fractional_seed(self):
        columns=[(0,0,collections.Counter(A=2),collections.Counter(A=3))]
        self.assertFalse(replay(columns,[1],collections.Counter(A=1),'A',1)['complete'])

    def test_actual_graph_components(self):
        columns=[(0,0,collections.Counter(A=1),collections.Counter(B=1)),
                 (1,0,collections.Counter(B=1),collections.Counter(A=2)),
                 (2,0,collections.Counter(A=1),collections.Counter(C=1))]
        units=components(['A','B','C'],columns)
        self.assertIn({'A','B'},list(map(set,units)))
        self.assertEqual(set(units[-1]),{'C'})

    def test_slot_substitution_preserves_counts(self):
        p={'inputs':[], 'rawSlots':[{'id':'A','count':2},None,{'id':'C','count':1}],
           'substitutes':{'0':[{'id':'B','count':3}]}}
        options=variants(p)
        self.assertEqual(len(options),2)
        self.assertEqual(options[1][('B',0,'')],3)
        self.assertEqual(options[1][('C',0,'')],1)


if __name__=='__main__':unittest.main()
