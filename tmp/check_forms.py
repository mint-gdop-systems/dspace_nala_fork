import re

xml = open('/home/administrator/dspace-prod-test/dspace-source/dspace/config/submission-forms.xml').read()

form_names = ['eArchiveForm','eManuscriptForm','eMicrofilmForm','eMagazineForm','eNewspaperForm','eJournalForm','ebookForm']
checks = {'refcode':'dc-qualifier>refcode<','author':'dc-qualifier>author<','subject':'dc-element>subject<','isbn':'dc-qualifier>isbn<'}

for fname in form_names:
    m = re.search(r'<form name="' + fname + r'">(.*?)</form>', xml, re.DOTALL)
    if not m:
        print(fname + ': NOT FOUND')
        continue
    body = m.group(1)
    row = fname + ': '
    for k, v in checks.items():
        row += k + '=' + ('YES' if v in body else 'NO ') + '  '
    print(row)
