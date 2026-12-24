import collections
import unittest
from tds_compressed_replay import replay_compressed
from tds_global_flow_probe import load_all


class JointScheduleTests(unittest.TestCase):
    def test_alternating_cycle_compression_preserves_finite_fuel(self):
        cols=[(0,0,collections.Counter(A=1,F=1),collections.Counter(B=1)),
              (1,0,collections.Counter(B=1),collections.Counter(A=1,C=1))]
        w=replay_compressed(cols,[10**9,10**9],collections.Counter(A=1,F=10**9),'C',10**9)
        self.assertTrue(w['complete'])
        self.assertLess(len(w['schedule']),10)
        self.assertEqual(w['available']['F'],0)
        self.assertEqual(w['available']['A'],1)

    def test_compression_cannot_invent_one_missing_fuel(self):
        cols=[(0,0,collections.Counter(A=1,F=1),collections.Counter(B=1)),
              (1,0,collections.Counter(B=1),collections.Counter(A=1,C=1))]
        w=replay_compressed(cols,[100,100],collections.Counter(A=1,F=99),'C',100)
        self.assertFalse(w['complete'])
        self.assertEqual(w['available']['C'],99)

    def test_all_output_closure_includes_byproduct_supply(self):
        d={'root':{'id':'B','count':1},'patterns':[{'inputs':[{'id':'R','count':1}],
              'outputs':[{'id':'A','count':1},{'id':'B','count':1}]}]}
        keys,cols=load_all(d)
        self.assertEqual(len(cols),1)
        self.assertIn(('R',0,''),keys)


if __name__=='__main__':unittest.main()
