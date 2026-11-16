"""Auditoria HTTP local. Tokens somente em memoria; nao imprime respostas de login.
Reexecutar cria novas fixtures; nao limpa nem modifica dados de outras frentes.
"""
import datetime
import json
import os
import base64
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

BASE = 'http://127.0.0.1:8000'
RUN = datetime.datetime.now().strftime('%y%m%d%H%M%S')
PASSWORD = 'AuditSeg!2026Local#'
RESULTS = []