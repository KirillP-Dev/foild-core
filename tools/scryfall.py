import urllib.request

HEADERS = {"User-Agent": "Foild", "Accept": "*/*"}


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS)) as answer:
        return answer.read()
