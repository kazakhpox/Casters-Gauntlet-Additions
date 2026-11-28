"""Generates models, recipes, research entries, tags and lang files. usage: python3 make_data.py <resources dir>"""
import json, os, sys
R = sys.argv[1]
def w(path, obj):
    p = os.path.join(R, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8') as f: json.dump(obj, f, indent=2, ensure_ascii=False); f.write('\n')

SOURCES = {
    'flux': dict(mod=None, catalyst={'tag': 'c:storage_blocks/redstone'},
                 comps=[{'tag': 'c:ingots/gold'}, {'tag': 'c:dusts/redstone'}, {'tag': 'c:ingots/copper'}, {'tag': 'c:dusts/redstone'}],
                 aspects=[('potentia', 16), ('machina', 8), ('praecantatio', 8)], col=-2, row=0),
    'pneumatic': dict(mod='create', catalyst={'item': 'create:copper_backtank'},
                 comps=[{'item': 'create:fluid_pipe'}, {'tag': 'c:ingots/brass'}, {'item': 'create:propeller'}, {'tag': 'c:ingots/brass'}],
                 aspects=[('aer', 16), ('machina', 8), ('motus', 8)], col=0, row=0),
    'mana': dict(mod='botania', catalyst={'item': 'botania:mana_pearl'},
                 comps=[{'item': 'botania:manasteel_ingot'}, {'item': 'botania:livingwood_twig'}, {'item': 'botania:manasteel_ingot'}, {'item': 'botania:mana_powder'}],
                 aspects=[('praecantatio', 16), ('herba', 8), ('auram', 8)], col=2, row=0),
}
CAPS = {'iron': ('iron', 1), 'copper': ('copper', 2), 'gold': ('gold', 3), 'silver': ('silver', 4),
        'thaumium': ('thaumium', 6), 'void_metal': ('void', 9)}

def cond(mod):
    return {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': mod}]} if mod else {}

inlays = []
for s, d in SOURCES.items():
    item = f'classic_gauntlet:magic_circuit_inlay_{s}'; inlays.append(item)
    w(f'assets/classic_gauntlet/models/item/magic_circuit_inlay_{s}.json',
      {'parent': 'item/generated', 'textures': {'layer0': f'classic_gauntlet:item/magic_circuit_inlay_{s}'}})
    w(f'data/classic_gauntlet/recipe/magic_circuit_inlay/{s}.json', {**cond(d['mod']),
        'type': 'thaumaturge:infusion',
        'aspects': [{'amount': n, 'aspect': f'thaumaturge:{a}'} for a, n in d['aspects']],
        'catalyst': d['catalyst'],
        'components': [{'item': 'thaumaturge:salis_mundus'}] + d['comps'],
        'instability': 4,
        'research': {'entry': f'classic_gauntlet:inlay_{s}'},
        'result': {'id': item}})
    recipes = [f'classic_gauntlet:magic_circuit_inlay/{s}']
    for capname, (capid, cost) in CAPS.items():
        rid = f'gauntlet/{capname}_{s}'; recipes.append(f'classic_gauntlet:{rid}')
        w(f'data/classic_gauntlet/recipe/{rid}.json', {**cond(d['mod']),
            'type': 'thaumaturge:arcane_workbench_shapeless', 'crystals': [],
            'ingredients': [{'item': f'casters_gauntlet:focus_setting_{capname}'}, {'item': f'casters_gauntlet:finger_caps_{capname}'},
                            {'item': item}, {'item': 'minecraft:leather'}],
            'research': {'entry': f'classic_gauntlet:inlay_{s}'},
            'result': {'id': 'casters_gauntlet:casters_gauntlet_basic', 'count': 1,
                       'components': {'thaumaturge:wand_parts': {'cap': f'casters_gauntlet:{capid}', 'rod': f'classic_gauntlet:{s}'}}},
            'vis': cost * 9 * 6})
    w(f'data/classic_gauntlet/thaumaturge/research_entry/inlay_{s}.json', {**cond(d['mod']),
        'category': 'classic_gauntlet:classic_gauntlet',
        'name': f'research.classic_gauntlet.inlay_{s}.title',
        'parents': ['casters_gauntlet:base_casters_gauntlet', 'thaumaturge:infusion'],
        'column': d['col'], 'row': d['row'], 'icons': [item],
        'stages': [
            {'text': f'research.classic_gauntlet.inlay_{s}.stage_0',
             'required_knowledge': [{'type': 'theory', 'category': 'classic_gauntlet:classic_gauntlet', 'amount': 1}]},
            {'text': f'research.classic_gauntlet.inlay_{s}.stage_1', 'recipes': recipes}],
        'note_aspects': [{'aspect': f'thaumaturge:{a}', 'amount': max(2, n // 4)} for a, n in d['aspects']],
        'complexity': 3})
w('data/classic_gauntlet/thaumaturge/research_category/classic_gauntlet.json', {
    'background': 'thaumaturge:textures/gui/gui_research_back_2.png',
    'overlay_background': 'thaumaturge:textures/gui/gui_research_back_over.png',
    'icon': 'classic_gauntlet:textures/research/cat_classic_gauntlet.png',
    'index': 8,
    'required_research': 'thaumaturge:base_auromancy',
    'formula': [{'aspect': 'thaumaturge:' + a, 'amount': n} for a, n in
                [('potentia', 20), ('machina', 20), ('praecantatio', 10), ('aer', 10), ('herba', 5)]]})
w('data/casters_gauntlet/tags/item/magic_circuit_inlay.json', {'replace': False, 'values': inlays})
print('data written')
