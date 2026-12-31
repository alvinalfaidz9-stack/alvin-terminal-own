import io, sys, traceback
_g = {}
def run(code):
    buf = io.StringIO()
    lama = sys.stdout
    sys.stdout = buf
    try:
        try:
            hasil = eval(code, _g)
            if hasil is not None:
                print(repr(hasil))
        except SyntaxError:
            exec(code, _g)
    except Exception:
        traceback.print_exc(file=buf)
    finally:
        sys.stdout = lama
    return buf.getvalue()
