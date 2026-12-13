import os
import sys

# Make `import config`, `import api.client` work when pytest is run from the frontend folder.
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
